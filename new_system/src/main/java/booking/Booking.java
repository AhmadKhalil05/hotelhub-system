package booking;

import domain.BookingStatus;
import domain.DateRange;
import domain.ExtraKind;
import domain.Guest;
import domain.Money;
import domain.PaymentRecord;
import room.Room;

import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public class Booking {

    private final UUID id;
    private final Guest guest;
    private final Room room;
    private final DateRange stay;
    private final Set<ExtraKind> extras;
    private final String specialRequests;
    private final Money total;
    private BookingState state;
    private Optional<PaymentRecord> payment = Optional.empty();

    // package-private: only BookingBuilder creates bookings
    Booking(
            UUID id,
            Guest guest,
            Room room,
            DateRange stay,
            Set<ExtraKind> extras,
            String specialRequests,
            Money total,
            BookingState state
    ) {
        this.id = Objects.requireNonNull(id);
        this.guest = Objects.requireNonNull(guest);
        this.room = Objects.requireNonNull(room);
        this.stay = Objects.requireNonNull(stay);
        this.extras = Set.copyOf(extras);
        this.specialRequests = Objects.requireNonNull(specialRequests);
        this.total = Objects.requireNonNull(total);
        this.state = Objects.requireNonNull(state);
    }

    public UUID id() {
        return id;
    }

    public Guest guest() {
        return guest;
    }

    public Room room() {
        return room;
    }

    public DateRange stay() {
        return stay;
    }

    public Set<ExtraKind> extras() {
        return extras;
    }

    public String specialRequests() {
        return specialRequests;
    }

    public Money total() {
        return total;
    }

    public Optional<PaymentRecord> payment() {
        return payment;
    }

    public BookingStatus status() {
        return state.status();
    }

    public boolean blocksDates() {
        return state.blocksDates();
    }

    BookingState state() {
        return state;
    }

    void transition(BookingState next) {
        this.state = Objects.requireNonNull(next);
    }

    void recordPayment(PaymentRecord p) {
        this.payment = Optional.of(p);
    }

    void restore(BookingSnapshot snapshot) {
        if (!snapshot.bookingId().equals(id)) {
            throw new IllegalArgumentException(
                    "Snapshot belongs to another booking."
            );
        }
        this.state = snapshot.state();
        this.payment = snapshot.payment();
    }

    @Override
    public String toString() {
        return id + " | room " + room.number() + " | " + stay
                + " | " + status() + " | total " + total;
    }
}