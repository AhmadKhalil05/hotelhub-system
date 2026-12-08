package domain;

import java.time.Instant;
import java.util.UUID;

public class HousekeepingTask {

    private final UUID id;
    private final UUID bookingId;
    private final int roomNumber;
    private final Instant createdAt;
    private final boolean completed;

    public HousekeepingTask(
            UUID bookingId,
            int roomNumber,
            Instant createdAt) {

        this(
                UUID.randomUUID(),
                bookingId,
                roomNumber,
                createdAt,
                false
        );
    }

    private HousekeepingTask(
            UUID id,
            UUID bookingId,
            int roomNumber,
            Instant createdAt,
            boolean completed) {

        this.id = id;
        this.bookingId = bookingId;
        this.roomNumber = roomNumber;
        this.createdAt = createdAt;
        this.completed = completed;
    }

    public HousekeepingTask complete() {

        if (completed) {
            return this;
        }

        return new HousekeepingTask(
                id,
                bookingId,
                roomNumber,
                createdAt,
                true
        );
    }

    public boolean completed() {
        return completed;
    }

    public UUID bookingId() {
        return bookingId;
    }

    public int roomNumber() {
        return roomNumber;
    }
}