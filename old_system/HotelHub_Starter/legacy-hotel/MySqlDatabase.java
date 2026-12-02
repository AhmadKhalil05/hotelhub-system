import java.util.ArrayList;
import java.util.List;

/** Pretend MySQL connection. (Prints SQL instead of talking to a real server.) */
public class MySqlDatabase {
    private static final List<String> TABLE = new ArrayList<>();

    public MySqlDatabase() {
        System.out.println("[MySQL] Connecting to jdbc:mysql://localhost:3306/hotel ...");
    }

    public void insert(String row) {
        TABLE.add(row);
        System.out.println("[MySQL] INSERT INTO bookings VALUES (" + row + ")");
    }

    public void delete(String row) {
        TABLE.remove(row);
        System.out.println("[MySQL] DELETE FROM bookings WHERE row = (" + row + ")");
    }

    public List<String> selectAll() {
        return TABLE;
    }
}
