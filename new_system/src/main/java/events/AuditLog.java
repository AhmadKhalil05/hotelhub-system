package events;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface AuditLog {

    void record(String action, UUID bookingId, Instant at);

    List<String> entries();
}