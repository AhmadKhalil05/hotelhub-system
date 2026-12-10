package pricing.decorator;


import domain.DateRange;
import room.Room;

import java.math.BigDecimal;

public class RoomChargeCalculator implements PriceCalculator {
    @Override
    public BigDecimal subtotal(Room room, DateRange stay) {
        return room.charge(stay.nights());
    }
}
