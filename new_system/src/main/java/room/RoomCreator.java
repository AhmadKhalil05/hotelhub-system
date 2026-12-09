package room;

import domain.RoomStatus;

public abstract class RoomCreator {

    public Room create(int number, RoomStatus status) {
        return createRoom(number, status);
    }

    protected abstract Room createRoom(
            int number,
            RoomStatus status
    );
}