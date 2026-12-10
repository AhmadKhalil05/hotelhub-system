
package commands;

import booking.BookingService;
import booking.BookingSnapshot;

import java.util.UUID;

public class CancelBookingCommand implements Command {

    private final BookingService receiver;
    private final UUID id;

    private BookingSnapshot before;
    private BookingSnapshot after;

    public CancelBookingCommand(BookingService receiver, UUID id) {
        this.receiver = receiver;
        this.id = id;
    }

    @Override
    public void execute() {
        before = receiver.snapshot(id);

        receiver.cancel(id);

        after = receiver.snapshot(id);
    }

    @Override
    public void undo() {
        if (before == null || after == null) {
            throw new IllegalStateException(
                    "Cancel command has not been executed."
            );
        }

        receiver.undoCancel(before, after);
    }

    @Override
    public String name() {
        return "CANCEL_BOOKING";
    }

    @Override
    public UUID bookingId() {
        return id;
    }
}
