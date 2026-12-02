import java.util.List;

public class HousekeepingStaff implements HotelService {
    private HotelManager manager;

    public HousekeepingStaff(HotelManager manager) {
        this.manager = manager;
    }

    @Override
    public int bookRoom(String guestName, String guestEmail, String roomType, int nights) {
        throw new UnsupportedOperationException("Housekeeping cannot book rooms");
    }

    @Override
    public void cancelBooking(int bookingId) {
        throw new UnsupportedOperationException("Housekeeping cannot cancel bookings");
    }

    @Override
    public void cleanRoom(int roomNumber) {
        manager.cleanRoom(roomNumber);
    }

    @Override
    public void generateMonthlyReport() { }        // not my job

    @Override
    public void sendPromotionalEmails(List<String> emails) { }   // not my job
}
