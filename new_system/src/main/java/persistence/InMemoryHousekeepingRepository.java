package persistence;

import domain.HousekeepingTask;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public class InMemoryHousekeepingRepository implements HousekeepingRepository {

    private final Map<UUID, HousekeepingTask> data = new LinkedHashMap<>();

    @Override
    public synchronized Optional<HousekeepingTask> find(UUID taskId) {
        return Optional.ofNullable(data.get(taskId));
    }

    @Override
    public synchronized Optional<HousekeepingTask> byBooking(UUID id) {
        return data.values().stream()
                .filter(t -> t.bookingId().equals(id))
                .findFirst();
    }

    @Override
    public synchronized List<HousekeepingTask> all() {
        return List.copyOf(data.values());
    }

    @Override
    public synchronized void save(HousekeepingTask task) {
        data.put(task.id(), task);
    }

    @Override
    public synchronized void removeByBooking(UUID id) {
        data.values().removeIf(t -> t.bookingId().equals(id));
    }
}