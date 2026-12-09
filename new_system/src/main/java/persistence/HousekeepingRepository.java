package persistence;

import domain.HousekeepingTask;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface HousekeepingRepository {

    Optional<HousekeepingTask> find(UUID taskId);

    Optional<HousekeepingTask> byBooking(UUID id);

    List<HousekeepingTask> all();

    void save(HousekeepingTask task);

    void removeByBooking(UUID id);
}