package events;

import domain.BookingStatus;
import domain.Guest;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public class BookingEvent {

    private final UUID bookingId;
    private final BookingEventType type;
    private final Guest guest;
    private final int roomNumber;
    private final Optional<BookingStatus> previous;
    private final BookingStatus current;
    private final Instant occurredAt;

    public BookingEvent(
            UUID bookingId,
            BookingEventType type,
            Guest guest,
            int roomNumber,
            Optional<BookingStatus> previous,
            BookingStatus current,
            Instant occurredAt) {

        this.bookingId = bookingId;
        this.type = type;
        this.guest = guest;
        this.roomNumber = roomNumber;
        this.previous = previous;
        this.current = current;
        this.occurredAt = occurredAt;
    }

    public UUID bookingId() {
        return bookingId;
    }

    public BookingEventType type() {
        return type;
    }

    public Guest guest() {
        return guest;
    }

    public int roomNumber() {
        return roomNumber;
    }

    public Optional<BookingStatus> previous() {
        return previous;
    }

    public BookingStatus current() {
        return current;
    }

    public Instant occurredAt() {
        return occurredAt;
    }
}