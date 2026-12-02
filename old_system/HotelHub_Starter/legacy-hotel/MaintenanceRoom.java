/** A room that is temporarily closed for repairs. */
public class MaintenanceRoom extends Room {

    public MaintenanceRoom(int number) {
        super(number, "MAINTENANCE", 0);
    }

    @Override
    public double getPrice() {
        throw new IllegalStateException("Room " + number + " is under maintenance");
    }

    @Override
    public void setPrice(double price) {
        throw new UnsupportedOperationException("Cannot price a room under maintenance");
    }
}
