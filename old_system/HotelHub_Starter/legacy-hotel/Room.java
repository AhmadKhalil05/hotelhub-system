public class Room {
    protected int number;
    protected String type;   // "SINGLE", "DOUBLE", "SUITE"
    protected double price;  // price per night
    public boolean clean = true;

    public Room(int number, String type, double price) {
        this.number = number;
        this.type = type;
        this.price = price;
    }

    public int getNumber() { return number; }
    public String getType() { return type; }
    public double getPrice() { return price; }
    public void setPrice(double price) { this.price = price; }
}
