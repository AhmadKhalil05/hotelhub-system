package pricing.decorator;

import domain.DateRange;
import room.Room;

import java.math.BigDecimal;

public interface PriceCalculator {

    public BigDecimal subtotal(Room room, DateRange stay);
}
