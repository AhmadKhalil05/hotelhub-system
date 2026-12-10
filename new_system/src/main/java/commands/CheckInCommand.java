
package commands;

import booking.BookingService;
import booking.BookingSnapshot;

import java.util.UUID;

public class CheckInCommand implements Command {

    private final BookingService receiver;
    private final UUID id;

    private BookingSnapshot before;
    private BookingSnapshot after;

    public CheckInCommand(BookingService receiver, UUID id) {
        this.receiver = receiver;
        this.id = id;
    }

    @Override
    public void execute() {
        before = receiver.snapshot(id);

        receiver.checkIn(id);

        after = receiver.snapshot(id);
    }

    @Override
    public void undo() {
        if (before == null || after == null) {
            throw new IllegalStateException(
                    "Check-in command has not been executed."
            );
        }

        receiver.undoCheckIn(before, after);
    }

    @Override
    public String name() {
        return "CHECK_IN";
    }

    @Override
    public UUID bookingId() {
        return id;
    }
}
