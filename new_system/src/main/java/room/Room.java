package room;

import domain.RoomStatus;

import java.math.BigDecimal;
import java.util.Objects;
import errors.InvalidStateTransitionException;
import errors.RoomNotAvailableException;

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


    // AVAILABLE -> OCCUPIED  (check-in)
    public void occupy() {
        if (status != RoomStatus.AVAILABLE) {
            throw new RoomNotAvailableException(
                    "Room " + number + " is " + status + ", cannot check in."
            );
        }
        status = RoomStatus.OCCUPIED;
    }

    // OCCUPIED -> DIRTY  (check-out)
    public void markDirty() {
        move(RoomStatus.OCCUPIED, RoomStatus.DIRTY);
    }

    // DIRTY -> AVAILABLE  (housekeeping finished)
    public void markClean() {
        move(RoomStatus.DIRTY, RoomStatus.AVAILABLE);
    }

    // OCCUPIED -> AVAILABLE  (undo check-in)
    public void undoOccupy() {
        move(RoomStatus.OCCUPIED, RoomStatus.AVAILABLE);
    }

    // DIRTY -> OCCUPIED  (undo check-out)
    public void undoDirty() {
        move(RoomStatus.DIRTY, RoomStatus.OCCUPIED);
    }

    private void move(RoomStatus from, RoomStatus to) {
        if (status != from) {
            throw new InvalidStateTransitionException(
                    "Room " + number + " is " + status
                            + ", expected " + from + "."
            );
        }
        status = to;
    }
}

