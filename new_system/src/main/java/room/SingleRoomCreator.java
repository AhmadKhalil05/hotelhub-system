package room;

import domain.RoomStatus;

public class SingleRoomCreator extends RoomCreator {

    @Override
    protected Room createRoom(
            int number,
            RoomStatus status
    ) {
        return new SingleRoom(number, status);
    }
}