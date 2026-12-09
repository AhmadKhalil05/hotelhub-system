package booking;

import domain.BookingStatus;

public class CheckedOutState extends BookingState {

    public CheckedOutState() {
        super(BookingStatus.CHECKED_OUT);
    }

    @Override
    public boolean blocksDates() {
        return false;
    }
}