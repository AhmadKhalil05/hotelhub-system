package events;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class AuditListener implements BookingListener, AuditLog {

    private final List<String> lines = new ArrayList<>();

    @Override
    public void onEvent(BookingEvent event) {

        String action = event.type()
                + " | Status: " + event.current();

        record(
                action,
                event.bookingId(),
                event.occurredAt()
        );
    }

    @Override
    public void record(
            String action,
            UUID bookingId,
            Instant at) {

        lines.add(
                "Booking: " + bookingId
                        + " | Action: " + action
                        + " | At: " + at
        );
    }

    @Override
    public List<String> entries() {
        return List.copyOf(lines);
    }
}