package pricing.decorator;


import java.math.BigDecimal;

public class RoomChargeCalculator implements PriceCalculator {
    @Override
    public BigDecimal subtotal(Room room, DateRange stay) {
        return room.charge(stay.nights());
    }
}
