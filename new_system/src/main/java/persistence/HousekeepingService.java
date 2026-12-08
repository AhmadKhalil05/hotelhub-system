
package persistence;

import domain.HousekeepingTask;

import events.BookingEvent;
import events.BookingEventType;
import events.BookingListener;


import java.time.Clock;
import java.util.List;
import java.util.UUID;

public class HousekeepingService implements BookingListener {

    private final HousekeepingRepository tasks;
    private final RoomRepository rooms;
    private final Clock clock;

    public HousekeepingService(
            HousekeepingRepository tasks,
            RoomRepository rooms,
            Clock clock) {

        this.tasks = tasks;
        this.rooms = rooms;
        this.clock = clock;
    }

    @Override
    public void onEvent(BookingEvent event) {

        if (event.type() != BookingEventType.CHECKED_OUT) {
            return;
        }

        if (tasks.byBooking(event.bookingId()).isPresent()) {
            return;
        }

        HousekeepingTask task = new HousekeepingTask(
                event.bookingId(),
                event.roomNumber(),
                clock.instant()
        );

        tasks.save(task);
    }

    public List<HousekeepingTask> listTasks() {
        return List.copyOf(tasks.all());
    }

    public void markClean(UUID taskId) {

        HousekeepingTask task = tasks.find(taskId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Housekeeping task not found")
                );

        if (task.completed()) {
            return;
        }

        Room room = rooms.find(task.roomNumber())
                .orElseThrow(() ->
                        new IllegalArgumentException("Room not found")
                );

        HousekeepingTask completedTask = task.complete();

        room.markClean();

        tasks.save(completedTask);
        rooms.save(room);
    }
}
