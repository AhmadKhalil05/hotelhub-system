package booking;

import domain.DateRange;
import domain.ExtraKind;
import domain.Guest;
import domain.Money;
import errors.ValidationException;
import pricing.strategy.PricingService;
import room.Room;

import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public class BookingBuilder {

    private final PricingService pricing;
    private Guest guest;
    private Room room;
    private DateRange stay;
    private final Set<ExtraKind> extras = EnumSet.noneOf(ExtraKind.class);
    private String specialRequests = "";

    public BookingBuilder(PricingService pricing) {
        this.pricing = Objects.requireNonNull(pricing);
    }

    public BookingBuilder guest(Guest g) {
        this.guest = g;
        return this;
    }

    public BookingBuilder room(Room r) {
        this.room = r;
        return this;
    }

    public BookingBuilder stay(DateRange d) {
        this.stay = d;
        return this;
    }

    public BookingBuilder extra(ExtraKind e) {
        this.extras.add(Objects.requireNonNull(e));
        return this;
    }

    public BookingBuilder requests(String text) {
        this.specialRequests = text == null ? "" : text.trim();
        return this;
    }

    public Booking build() {
        if (guest == null) {
            throw new ValidationException("Guest is required.");
        }
        if (room == null) {
            throw new ValidationException("Room is required.");
        }
        if (stay == null) {
            throw new ValidationException("Stay dates are required.");
        }

        Money total = pricing.quote(guest, room, stay, extras);

        return new Booking(
                UUID.randomUUID(),
                guest,
                room,
                stay,
                extras,
                specialRequests,
                total,
                new PendingState()
        );
    }
}