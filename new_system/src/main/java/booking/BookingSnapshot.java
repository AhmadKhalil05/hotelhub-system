package booking;

import domain.HousekeepingTask;
import domain.PaymentRecord;
import domain.RoomStatus;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public final class BookingSnapshot {

    private final UUID bookingId;
    private final BookingState state;
    private final RoomStatus roomStatus;
    private final Optional<PaymentRecord> payment;
    private final Optional<HousekeepingTask> task;

    public BookingSnapshot(
            UUID bookingId,
            BookingState state,
            RoomStatus roomStatus,
            Optional<PaymentRecord> payment,
            Optional<HousekeepingTask> task
    ) {
        this.bookingId = Objects.requireNonNull(bookingId);
        this.state = Objects.requireNonNull(state);
        this.roomStatus = Objects.requireNonNull(roomStatus);
        this.payment = Objects.requireNonNull(payment);
        this.task = Objects.requireNonNull(task);
    }

    public UUID bookingId() {
        return bookingId;
    }

    public BookingState state() {
        return state;
    }

    public RoomStatus roomStatus() {
        return roomStatus;
    }

    public Optional<PaymentRecord> payment() {
        return payment;
    }

    public Optional<HousekeepingTask> task() {
        return task;
    }

    // True when nothing changed between the two snapshots.
    // PaymentRecord and HousekeepingTask are immutable, so a changed
    // payment/task is always a different object.
    public boolean matches(BookingSnapshot other) {
        return other != null
                && bookingId.equals(other.bookingId)
                && state.status() == other.state.status()
                && roomStatus == other.roomStatus
                && payment.equals(other.payment)
                && task.equals(other.task);
    }
}