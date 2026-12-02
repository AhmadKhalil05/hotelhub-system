import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class HotelManager implements HotelService {

    private List<Room> rooms = new ArrayList<>();
    // bookingId -> "guestName,guestEmail,roomNumber,nights,total"
    private Map<Integer, String> bookings = new HashMap<>();
    private int nextId = 1;
    private MySqlDatabase db = new MySqlDatabase();
    private EmailSender email = new EmailSender();

    public HotelManager() {
        rooms.add(new Room(101, "SINGLE", 50));
        rooms.add(new Room(102, "SINGLE", 50));
        rooms.add(new Room(201, "DOUBLE", 80));
        rooms.add(new MaintenanceRoom(202));
        rooms.add(new Room(301, "SUITE", 150));
    }

    @Override
    public int bookRoom(String guestName, String guestEmail, String roomType, int nights) {
        if (guestName == null || guestName.equals("") || nights <= 0) {
            System.out.println("ERROR: invalid booking data");
            return -1;
        }
        Room room = null;
        for (Room r : rooms) {
            if (r instanceof MaintenanceRoom) continue;   // skip broken rooms
            if (r.getType().equals(roomType) && !isBooked(r.getNumber())) {
                room = r;
                break;
            }
        }
        if (room == null) {
            System.out.println("ERROR: no " + roomType + " room available");
            return -1;
        }

        // ----- pricing -----
        double total = room.getPrice() * nights;
        switch (roomType) {
            case "SINGLE":
                break;
            case "DOUBLE":
                total = total + 10 * nights;        // breakfast for two
                break;
            case "SUITE":
                total = total + 30 * nights;        // butler service
                total = total + 25;                 // welcome basket
                break;
            default:
                System.out.println("ERROR: unknown room type");
                return -1;
        }
        int month = LocalDate.now().getMonthValue();
        if (month == 7 || month == 8) {
            total = total * 1.20;                   // summer season
        }
        if (nights >= 7) {
            total = total * 0.90;                   // long stay discount
        }
        if (guestName.startsWith("VIP:")) {
            total = total * 0.85;                   // VIP guests
        }
        total = total * 1.16;                       // VAT 16%

        // ----- persistence -----
        int id = nextId++;
        String row = guestName + "," + guestEmail + "," + room.getNumber() + "," + nights
                + "," + total;
        bookings.put(id, row);
        db.insert(id + "," + row);

        // ----- notification -----
        String html = "<h1>Booking confirmed</h1><p>Dear " + guestName + ", room "
                + room.getNumber() + " is yours for " + nights + " nights. Total: "
                + String.format("%.2f", total) + " USD</p>";
        email.send(guestEmail, "Your booking #" + id, html);

        // ----- receipt -----
        System.out.println("==============================");
        System.out.println(" RECEIPT #" + id);
        System.out.println(" Guest : " + guestName);
        System.out.println(" Room  : " + room.getNumber() + " (" + roomType + ")");
        System.out.println(" Nights: " + nights);
        System.out.printf(" Total : %.2f USD%n", total);
        System.out.println("==============================");
        return id;
    }

    @Override
    public void cancelBooking(int bookingId) {
        String row = bookings.get(bookingId);
        if (row == null) {
            System.out.println("ERROR: booking not found");
            return;
        }
        String[] parts = row.split(",");
        double total = Double.parseDouble(parts[4]);
        int nights = Integer.parseInt(parts[3]);
        double refund;
        if (parts[0].startsWith("VIP:")) {
            refund = total;                         // VIPs get everything back
        } else if (nights >= 7) {
            refund = total * 0.5;
        } else {
            refund = total * 0.8;
        }
        bookings.remove(bookingId);
        db.delete(bookingId + "," + row);
        email.send(parts[1], "Booking #" + bookingId + " cancelled",
                "<p>Refund: " + String.format("%.2f", refund) + " USD</p>");
    }

    @Override
    public void cleanRoom(int roomNumber) {
        for (Room r : rooms) {
            if (r.getNumber() == roomNumber) {
                r.clean = true;
                System.out.println("Room " + roomNumber + " cleaned");
            }
        }
    }

    @Override
    public void generateMonthlyReport() {
        double revenue = 0;
        for (String row : bookings.values()) {
            revenue += Double.parseDouble(row.split(",")[4]);
        }
        try {
            FileWriter fw = new FileWriter("report.txt");
            fw.write("MONTHLY REPORT\n");
            fw.write("Bookings: " + bookings.size() + "\n");
            fw.write("Revenue : " + String.format("%.2f", revenue) + "\n");
            fw.close();
        } catch (IOException e) {
            System.out.println("could not write report");
        }
    }

    @Override
    public void sendPromotionalEmails(List<String> emails) {
        for (String e : emails) {
            email.send(e, "Summer offer!", "<p>Book now and get 10% off long stays.</p>");
        }
    }

    private boolean isBooked(int roomNumber) {
        for (String row : bookings.values()) {
            if (Integer.parseInt(row.split(",")[2]) == roomNumber) return true;
        }
        return false;
    }
}
