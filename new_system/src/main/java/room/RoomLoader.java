package room;

import domain.RoomStatus;
import persistence.RoomRepository;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Objects;

public class RoomLoader {

    private final Map<String, RoomCreator> creators;
    private final RoomRepository rooms;

    public RoomLoader(
            Map<String, RoomCreator> creators,
            RoomRepository rooms
    ) {
        this.creators = Map.copyOf(creators);
        this.rooms = Objects.requireNonNull(rooms);
    }

    public void load(Path file) throws IOException {
        try (BufferedReader reader = Files.newBufferedReader(file)) {

            String line;

            while ((line = reader.readLine()) != null) {
                line = line.trim();

                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }

                String[] parts = line.split(";", -1);

                if (parts.length < 2 || parts.length > 3) {
                    throw new IllegalArgumentException(
                            "Invalid room record: " + line
                    );
                }

                String type = parts[0].trim();
                int number = Integer.parseInt(parts[1].trim());

                RoomStatus status = RoomStatus.AVAILABLE;

                if (parts.length == 3) {
                    status = RoomStatus.valueOf(parts[2].trim());
                }

                RoomCreator creator = creators.get(type);

                if (creator == null) {
                    throw new IllegalArgumentException(
                            "Unknown room type: " + type
                    );
                }

                Room room = creator.create(number, status);

                rooms.save(room);
            }
        }
    }
}