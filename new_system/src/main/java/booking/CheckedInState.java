package booking;

import domain.BookingStatus;

public class CheckedInState extends BookingState {

    public CheckedInState() {
        super(BookingStatus.CHECKED_IN);
    }

    @Override
    public void checkOut(Booking b, BookingService s) {
        s.depart(b);
    }
}