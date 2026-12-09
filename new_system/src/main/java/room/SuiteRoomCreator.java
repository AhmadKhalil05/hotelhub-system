package room;

import domain.RoomStatus;

public class SuiteRoomCreator extends RoomCreator {

    @Override
    protected Room createRoom(
            int number,
            RoomStatus status
    ) {
        return new SuiteRoom(number, status);
    }
}