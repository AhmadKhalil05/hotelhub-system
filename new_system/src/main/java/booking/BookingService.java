package booking;

import domain.BookingStatus;
import domain.MembershipLevel;
import domain.Money;
import domain.PaymentRecord;
import errors.InvalidStateTransitionException;
import errors.RoomNotAvailableException;
import errors.ValidationException;
import events.BookingEvent;
import events.BookingEventBus;
import events.BookingEventType;
import payment.PaymentGateway;
import persistence.BookingRepository;
import persistence.HousekeepingRepository;
import persistence.RoomRepository;
import pricing.strategy.PricingService;
import pricing.strategy.refundpolicy.RefundPolicy;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public class BookingService {

    private final BookingRepository bookings;
    private final RoomRepository rooms;
    private final HousekeepingRepository tasks;
    private final PricingService pricing;
    private final BookingEventBus events;
    private final Clock clock;
    private PaymentGateway activeGateway;
    private final Map<MembershipLevel, RefundPolicy> refunds;

    public BookingService(
            BookingRepository bookings,
            RoomRepository rooms,
            HousekeepingRepository tasks,
            PricingService pricing,
            BookingEventBus events,
            Clock clock,
            PaymentGateway activeGateway,
            Map<MembershipLevel, RefundPolicy> refunds
    ) {
        this.bookings = Objects.requireNonNull(bookings);
        this.rooms = Objects.requireNonNull(rooms);
        this.tasks = Objects.requireNonNull(tasks);
        this.pricing = Objects.requireNonNull(pricing);
        this.events = Objects.requireNonNull(events);
        this.clock = Objects.requireNonNull(clock);
        this.activeGateway = Objects.requireNonNull(activeGateway);
        this.refunds = Map.copyOf(refunds);

        if (!this.refunds.containsKey(MembershipLevel.REGULAR)) {
            throw new IllegalArgumentException(
                    "A REGULAR refund policy is required as the default."
            );
        }
    }

    // ================= public API (used by commands / UI) =================

    public BookingBuilder newBuilder() {
        return new BookingBuilder(pricing);
    }

    public void create(Booking b) {
        if (!b.room().canReserve()) {
            throw new RoomNotAvailableException(
                    "Room " + b.room().number() + " is under maintenance."
            );
        }
        bookings.addIfAvailable(b);
        publish(b, BookingEventType.CREATED, Optional.empty());
    }

    public void pay(UUID id) {
        Booking b = get(id);
        BookingStatus before = b.status();
        b.state().pay(b, this);
        bookings.update(b);
        publish(b, BookingEventType.CONFIRMED, Optional.of(before));
    }

    public void checkIn(UUID id) {
        Booking b = get(id);
        BookingStatus before = b.status();
        b.state().checkIn(b, this);
        bookings.update(b);
        publish(b, BookingEventType.CHECKED_IN, Optional.of(before));
    }

    public void checkOut(UUID id) {
        Booking b = get(id);
        BookingStatus before = b.status();
        b.state().checkOut(b, this);
        bookings.update(b);
        publish(b, BookingEventType.CHECKED_OUT, Optional.of(before));
    }

    public void cancel(UUID id) {
        Booking b = get(id);
        BookingStatus before = b.status();
        b.state().cancel(b, this);
        bookings.update(b);
        publish(b, BookingEventType.CANCELLED, Optional.of(before));
    }

    public void markNoShow(UUID id) {
        Booking b = get(id);
        BookingStatus before = b.status();
        b.state().markNoShow(b, this);
        bookings.update(b);
        publish(b, BookingEventType.NO_SHOW, Optional.of(before));
    }

    public void useGateway(PaymentGateway g) {
        this.activeGateway = Objects.requireNonNull(g);
    }

    public BookingSnapshot snapshot(UUID id) {
        Booking b = get(id);
        return new BookingSnapshot(
                id,
                b.state(),
                b.room().status(),
                b.payment(),
                tasks.byBooking(id)
        );
    }

    // ================= undo (used by commands) =================

    public void undoCheckIn(
            BookingSnapshot before,
            BookingSnapshot expectedAfter
    ) {
        Booking b = verifyUnchanged(before.bookingId(), expectedAfter);
        BookingStatus current = b.status();

        b.room().undoOccupy();
        b.restore(before);
        bookings.update(b);
        publish(b, BookingEventType.RESTORED, Optional.of(current));
    }

    public void undoCheckOut(
            BookingSnapshot before,
            BookingSnapshot expectedAfter
    ) {
        Booking b = verifyUnchanged(before.bookingId(), expectedAfter);
        BookingStatus current = b.status();

        tasks.removeByBooking(b.id());
        b.room().undoDirty();
        b.restore(before);
        bookings.update(b);
        publish(b, BookingEventType.RESTORED, Optional.of(current));
    }

    public void undoCancel(
            BookingSnapshot before,
            BookingSnapshot expectedAfter
    ) {
        Booking b = verifyUnchanged(before.bookingId(), expectedAfter);
        BookingStatus current = b.status();

        // U3: money already went back to the guest -> cannot undo.
        if (b.payment().isPresent()
                && b.payment().get().refunded().amount().signum() > 0) {
            PaymentRecord p = b.payment().get();
            throw new InvalidStateTransitionException(
                    "Cannot undo: a refund of " + p.refunded()
                            + " was already paid to the guest through " + p.provider()
                            + ". A refunded cancellation cannot be undone."
            );
        }

        // The dates were freed by the cancel; someone may have taken them.
        if (!b.room().canReserve()
                || !bookings.isAvailable(b.room().number(), b.stay(), b.id())) {
            throw new RoomNotAvailableException(
                    "Room " + b.room().number()
                            + " was booked again; cannot undo the cancellation."
            );
        }

        b.restore(before);
        bookings.update(b);
        publish(b, BookingEventType.RESTORED, Optional.of(current));
    }

    public void undoCreate(UUID id, BookingSnapshot expectedAfter) {
        Booking b = verifyUnchanged(id, expectedAfter);

        if (!b.state().canUndoCreate()) {
            throw new InvalidStateTransitionException(
                    "Booking is " + b.status() + "; creation cannot be undone."
            );
        }
        bookings.remove(id);
    }

    // ================= called by the states (package-private) =================

    // PENDING -> CONFIRMED
    void confirmPaid(Booking b) {
        PaymentRecord record = activeGateway.charge(b.total(), b.id());
        b.recordPayment(record);
        b.transition(new ConfirmedState());
    }

    // CONFIRMED -> CHECKED_IN (only on the check-in date)
    void arrive(Booking b) {
        LocalDate today = LocalDate.now(clock);
        if (!today.equals(b.stay().checkIn())) {
            throw new ValidationException(
                    "Check-in is only allowed on " + b.stay().checkIn()
                            + " (today is " + today + ")."
            );
        }
        b.room().occupy();
        b.transition(new CheckedInState());
    }

    // CHECKED_IN -> CHECKED_OUT
    // The housekeeping task is created by HousekeepingService
    // when it receives the CHECKED_OUT event.
    void depart(Booking b) {
        b.room().markDirty();
        b.transition(new CheckedOutState());
    }

    // CONFIRMED -> CANCELLED (with refund)
    void cancelPaid(Booking b) {
        RefundPolicy policy = refunds.getOrDefault(
                b.guest().membership(),
                refunds.get(MembershipLevel.REGULAR)
        );
        Money amount = policy.refund(b, LocalDate.now(clock));

        if (amount.amount().signum() > 0 && b.payment().isPresent()) {
            PaymentRecord paid = b.payment().get();
            paid.provider().refund(paid, amount);
            b.recordPayment(paid.withRefund(amount, clock.instant()));
        }
        b.transition(new CancelledState());
    }

    // CONFIRMED -> NO_SHOW (no refund)
    void noShow(Booking b) {
        if (LocalDate.now(clock).isBefore(b.stay().checkIn())) {
            throw new ValidationException(
                    "Cannot mark no-show before the check-in date."
            );
        }
        b.transition(new NoShowState());
    }

    // ================= helpers =================

    private Booking get(UUID id) {
        if (id == null) {
            throw new ValidationException("Booking id is required.");
        }
        return bookings.find(id).orElseThrow(
                () -> new ValidationException("No booking with id " + id)
        );
    }

    private Booking verifyUnchanged(UUID id, BookingSnapshot expectedAfter) {
        if (!snapshot(id).matches(expectedAfter)) {
            throw new InvalidStateTransitionException(
                    "Booking " + id + " changed after this action; cannot undo."
            );
        }
        return get(id);
    }

    private void publish(
            Booking b,
            BookingEventType type,
            Optional<BookingStatus> previous
    ) {
        events.publish(new BookingEvent(
                b.id(),
                type,
                b.guest(),
                b.room().number(),
                previous,
                b.status(),
                clock.instant()
        ));
    }
}