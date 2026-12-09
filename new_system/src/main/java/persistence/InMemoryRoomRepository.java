package persistence;

import room.Room;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class InMemoryRoomRepository implements RoomRepository {

    private final Map<Integer, Room> data = new LinkedHashMap<>();

    @Override
    public void save(Room room) {
        data.put(room.number(), room);
    }

    @Override
    public Optional<Room> find(int number) {
        return Optional.ofNullable(data.get(number));
    }

    @Override
    public List<Room> all() {
        return List.copyOf(data.values());
    }
}