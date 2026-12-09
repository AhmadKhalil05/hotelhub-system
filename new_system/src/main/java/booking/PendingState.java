package booking;

import domain.BookingStatus;

public class PendingState extends BookingState {

    public PendingState() {
        super(BookingStatus.PENDING);
    }

    @Override
    public void pay(Booking b, BookingService s) {
        s.confirmPaid(b);
    }

    @Override
    public void cancel(Booking b, BookingService s) {
        // Nothing was paid, so nothing to refund.
        b.transition(new CancelledState());
    }

    @Override
    public boolean canUndoCreate() {
        return true;
    }
}