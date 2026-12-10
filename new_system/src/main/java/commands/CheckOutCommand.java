
package commands;

import booking.BookingService;
import booking.BookingSnapshot;

import java.util.UUID;

public class CheckOutCommand implements Command {

    private final BookingService receiver;
    private final UUID id;

    private BookingSnapshot before;
    private BookingSnapshot after;

    public CheckOutCommand(BookingService receiver, UUID id) {
        this.receiver = receiver;
        this.id = id;
    }

    @Override
    public void execute() {
        before = receiver.snapshot(id);

        receiver.checkOut(id);

        after = receiver.snapshot(id);
    }

    @Override
    public void undo() {
        if (before == null || after == null) {
            throw new IllegalStateException(
                    "Check-out command has not been executed."
            );
        }

        receiver.undoCheckOut(before, after);
    }

    @Override
    public String name() {
        return "CHECK_OUT";
    }

    @Override
    public UUID bookingId() {
        return id;
    }
}
