package application;

import domain.HousekeepingTask;
import errors.InvalidStateTransitionException;
import errors.ValidationException;
import events.BookingEvent;
import events.BookingEventType;
import events.BookingListener;
import persistence.HousekeepingRepository;
import persistence.RoomRepository;
import room.Room;

import java.time.Clock;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public class HousekeepingService implements BookingListener {

    private final HousekeepingRepository tasks;
    private final RoomRepository rooms;
    private final Clock clock;

    public HousekeepingService(
            HousekeepingRepository tasks,
            RoomRepository rooms,
            Clock clock
    ) {
        this.tasks = Objects.requireNonNull(tasks);
        this.rooms = Objects.requireNonNull(rooms);
        this.clock = Objects.requireNonNull(clock);
    }

    // Observer: a check-out opens a cleaning task for that room.
    @Override
    public void onEvent(BookingEvent event) {
        if (event.type() != BookingEventType.CHECKED_OUT) {
            return;
        }
        if (tasks.byBooking(event.bookingId()).isPresent()) {
            return;
        }
        tasks.save(new HousekeepingTask(
                event.bookingId(),
                event.roomNumber(),
                clock.instant()
        ));
    }

    public List<HousekeepingTask> listTasks() {
        return tasks.all();
    }

    public void markClean(UUID taskId) {
        HousekeepingTask task = tasks.find(taskId).orElseThrow(
                () -> new ValidationException("No task with id " + taskId)
        );
        if (task.completed()) {
            throw new InvalidStateTransitionException(
                    "Task " + taskId + " is already completed."
            );
        }

        Room room = rooms.find(task.roomNumber()).orElseThrow(
                () -> new ValidationException(
                        "No room with number " + task.roomNumber()
                )
        );

        room.markClean();
        tasks.save(task.complete());
    }
}