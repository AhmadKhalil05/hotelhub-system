package room;

import domain.RoomStatus;

import java.math.BigDecimal;
import java.util.Objects;

public abstract class Room {

    private final int number;
    private RoomStatus status;

    protected Room(int number, RoomStatus status) {
        if (number <= 0) {
            throw new IllegalArgumentException(
                    "Room number must be positive."
            );
        }

        this.number = number;
        this.status = Objects.requireNonNull(
                status,
                "Room status is required."
        );
    }

    public int number() {
        return number;
    }

    public RoomStatus status() {
        return status;
    }

    public boolean canReserve() {
        return status != RoomStatus.MAINTENANCE;
    }

    public abstract BigDecimal charge(long nights);
}