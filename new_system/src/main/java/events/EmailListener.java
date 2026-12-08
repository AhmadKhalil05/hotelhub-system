package events;

import java.io.PrintStream;

public class EmailListener implements BookingListener {

    private final PrintStream out;

    public EmailListener(PrintStream out) {
        this.out = out;
    }

    @Override
    public void onEvent(BookingEvent event) {

        String email = event.guest().email().value();

        out.println(
                "[Email] To: " + email
                        + " | Booking: " + event.bookingId()
                        + " | Event: " + event.type()
                        + " | Status: " + event.current()
        );
    }
}