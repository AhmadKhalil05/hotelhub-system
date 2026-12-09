package booking;

import domain.BookingStatus;

public class CancelledState extends BookingState {

    public CancelledState() {
        super(BookingStatus.CANCELLED);
    }

    @Override
    public boolean blocksDates() {
        return false;
    }
}