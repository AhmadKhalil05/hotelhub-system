
package commands;

import booking.Booking;
import booking.BookingBuilder;
import booking.BookingService;
import booking.BookingSnapshot;

import java.util.Optional;
import java.util.UUID;

public class CreateBookingCommand implements Command {

    private final BookingService receiver;
    private final BookingBuilder builder;

    private Optional<Booking> booking = Optional.empty();
    private BookingSnapshot after;

    public CreateBookingCommand(
            BookingService receiver,
            BookingBuilder builder
    ) {
        this.receiver = receiver;
        this.builder = builder;
    }

    @Override
    public void execute() {
        // Build the booking only the first time.
        if (booking.isEmpty()) {
            booking = Optional.of(builder.build());
        }

        Booking current = booking.get();

        receiver.create(current);

        // Save the state after creation for undo.
        after = receiver.snapshot(current.id());
    }

    @Override
    public void undo() {
        if (booking.isEmpty() || after == null) {
            throw new IllegalStateException(
                    "Booking has not been created yet."
            );
        }

        receiver.undoCreate(bookingId(), after);
    }

    @Override
    public String name() {
        return "CREATE_BOOKING";
    }

    @Override
    public UUID bookingId() {
        return booking
                .map(Booking::id)
                .orElseThrow(() -> new IllegalStateException(
                        "Booking has not been created yet."
                ));
    }
}
