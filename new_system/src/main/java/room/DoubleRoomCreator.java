package room;

import domain.RoomStatus;

public class DoubleRoomCreator extends RoomCreator {

    @Override
    protected Room createRoom(
            int number,
            RoomStatus status
    ) {
        return new DoubleRoom(number, status);
    }
}