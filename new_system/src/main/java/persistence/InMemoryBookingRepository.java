package persistence;

import booking.Booking;
import domain.DateRange;
import errors.RoomNotAvailableException;
import errors.ValidationException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

public class InMemoryBookingRepository implements BookingRepository {

    private final Map<UUID, Booking> data = new LinkedHashMap<>();

    @Override
    public synchronized Optional<Booking> find(UUID id) {
        return Optional.ofNullable(data.get(id));
    }

    @Override
    public synchronized List<Booking> all() {
        return List.copyOf(data.values());
    }

    @Override
    public synchronized List<Booking> byRoom(int number) {
        return data.values().stream()
                .filter(b -> b.room().number() == number)
                .collect(Collectors.toUnmodifiableList());
    }

    @Override
    public synchronized void addIfAvailable(Booking b) {
        if (data.containsKey(b.id())) {
            throw new ValidationException(
                    "Booking " + b.id() + " already exists."
            );
        }
        if (!isAvailable(b.room().number(), b.stay(), b.id())) {
            throw new RoomNotAvailableException(
                    "Room " + b.room().number()
                            + " is already booked for " + b.stay() + "."
            );
        }
        data.put(b.id(), b);
    }

    @Override
    public synchronized void update(Booking b) {
        if (!data.containsKey(b.id())) {
            throw new ValidationException("No booking with id " + b.id());
        }
        data.put(b.id(), b);
    }

    @Override
    public synchronized void remove(UUID id) {
        data.remove(id);
    }

    @Override
    public synchronized boolean isAvailable(
            int number,
            DateRange stay,
            UUID exceptId
    ) {
        return data.values().stream()
                .filter(b -> b.room().number() == number)
                .filter(b -> !b.id().equals(exceptId))
                .filter(Booking::blocksDates)
                .noneMatch(b -> b.stay().overlaps(stay));
    }
}