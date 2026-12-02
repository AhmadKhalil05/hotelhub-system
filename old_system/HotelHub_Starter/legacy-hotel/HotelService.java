import java.util.List;

/**
 * Main service contract of the hotel system.
 * Every class that "does something" in the hotel implements this interface.
 */
public interface HotelService {
    int bookRoom(String guestName, String guestEmail, String roomType, int nights);
    void cancelBooking(int bookingId);
    void cleanRoom(int roomNumber);
    void generateMonthlyReport();
    void sendPromotionalEmails(List<String> emails);
}
