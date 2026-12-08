package events;

import java.io.PrintStream;

public class SmsListener implements BookingListener {

    private final PrintStream out;

    public SmsListener(PrintStream out) {
        this.out = out;
    }

    @Override
    public void onEvent(BookingEvent event) {

        event.guest().phone().ifPresent(phone ->
                out.println(
                        "[SMS] To: " + phone
                                + " | Booking: " + event.bookingId()
                                + " | Event: " + event.type()
                                + " | Status: " + event.current()
                )
        );
    }
}