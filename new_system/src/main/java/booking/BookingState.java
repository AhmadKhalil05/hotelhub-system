package booking;

import domain.BookingStatus;
import errors.InvalidStateTransitionException;

import java.util.Objects;

public abstract class BookingState {

    private final BookingStatus status;

    protected BookingState(BookingStatus status) {
        this.status = Objects.requireNonNull(status);
    }

    public BookingStatus status() {
        return status;
    }

    // Default: every action is not allowed.
    // Each concrete state overrides only what it allows.

    public void pay(Booking b, BookingService s) {
        throw notAllowed("pay");
    }

    public void checkIn(Booking b, BookingService s) {
        throw notAllowed("check in");
    }

    public void checkOut(Booking b, BookingService s) {
        throw notAllowed("check out");
    }

    public void cancel(Booking b, BookingService s) {
        throw notAllowed("cancel");
    }

    public void markNoShow(Booking b, BookingService s) {
        throw notAllowed("mark no-show for");
    }

    // Does this booking still hold the room for its dates?
    public boolean blocksDates() {
        return true;
    }

    public boolean canUndoCreate() {
        return false;
    }

    private InvalidStateTransitionException notAllowed(String action) {
        return new InvalidStateTransitionException(
                "Cannot " + action + " a booking that is " + status + "."
        );
    }
}