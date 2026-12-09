package booking;

import domain.BookingStatus;

public class NoShowState extends BookingState {

    public NoShowState() {
        super(BookingStatus.NO_SHOW);
    }

    @Override
    public boolean blocksDates() {
        return false;
    }
}