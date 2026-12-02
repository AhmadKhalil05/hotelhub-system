import java.util.List;

public class Main {
    public static void main(String[] args) {
        HotelManager hotel = new HotelManager();
        int a = hotel.bookRoom("Ahmad", "ahmad@mail.com", "SINGLE", 3);
        int b = hotel.bookRoom("VIP:Lina", "lina@mail.com", "SUITE", 8);
        hotel.bookRoom("Omar", "omar@mail.com", "DOUBLE", 2);
        hotel.bookRoom("Sara", "sara@mail.com", "DOUBLE", 1);   // no room left
        hotel.cancelBooking(a);
        hotel.generateMonthlyReport();
        hotel.sendPromotionalEmails(List.of("x@mail.com", "y@mail.com"));
        new HousekeepingStaff(hotel).cleanRoom(101);
    }
}
