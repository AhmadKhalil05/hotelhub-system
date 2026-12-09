package persistence;

import booking.Booking;
import domain.DateRange;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BookingRepository {

    Optional<Booking> find(UUID id);

    List<Booking> all();

    List<Booking> byRoom(int number);

    // Saves the booking only if its room is free for its dates.
    void addIfAvailable(Booking b);

    void update(Booking b);

    void remove(UUID id);

    // exceptId: a booking to ignore while checking (can be null).
    boolean isAvailable(int number, DateRange stay, UUID exceptId);
}