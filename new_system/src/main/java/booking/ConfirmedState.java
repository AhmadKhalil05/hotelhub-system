package booking;

import domain.BookingStatus;

public class ConfirmedState extends BookingState {

    public ConfirmedState() {
        super(BookingStatus.CONFIRMED);
    }

    @Override
    public void checkIn(Booking b, BookingService s) {
        s.arrive(b);
    }

    @Override
    public void cancel(Booking b, BookingService s) {
        s.cancelPaid(b);
    }

    @Override
    public void markNoShow(Booking b, BookingService s) {
        s.noShow(b);
    }
}