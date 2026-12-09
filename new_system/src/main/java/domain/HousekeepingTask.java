package domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public final class HousekeepingTask {

    private final UUID id;
    private final UUID bookingId;
    private final int roomNumber;
    private final Instant createdAt;
    private final boolean completed;

    public HousekeepingTask(UUID bookingId, int roomNumber, Instant createdAt) {
        this(UUID.randomUUID(), bookingId, roomNumber, createdAt, false);
    }

    private HousekeepingTask(
            UUID id,
            UUID bookingId,
            int roomNumber,
            Instant createdAt,
            boolean completed
    ) {
        this.id = Objects.requireNonNull(id);
        this.bookingId = Objects.requireNonNull(bookingId);
        this.roomNumber = roomNumber;
        this.createdAt = Objects.requireNonNull(createdAt);
        this.completed = completed;
    }

    public HousekeepingTask complete() {
        return new HousekeepingTask(
                id, bookingId, roomNumber, createdAt, true
        );
    }

    public UUID id() {
        return id;
    }

    public UUID bookingId() {
        return bookingId;
    }

    public int roomNumber() {
        return roomNumber;
    }

    public Instant createdAt() {
        return createdAt;
    }

    public boolean completed() {
        return completed;
    }
}