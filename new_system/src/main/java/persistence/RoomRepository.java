package persistence;

import room.Room;

import java.util.List;
import java.util.Optional;

public interface RoomRepository {

    void save(Room room);

    Optional<Room> find(int number);

    List<Room> all();
}