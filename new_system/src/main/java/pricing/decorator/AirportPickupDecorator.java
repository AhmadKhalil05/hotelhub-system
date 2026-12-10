package pricing.decorator;

import domain.DateRange;
import room.Room;

import java.math.BigDecimal;

public class AirportPickupDecorator extends ExtraDecorator {
    public AirportPickupDecorator(PriceCalculator inner) {
        super(inner);
    }

    @Override
    public BigDecimal subtotal(Room room, DateRange stay){
        BigDecimal basePrice = inner.subtotal(room, stay);

        BigDecimal airportPickupPrice =  BigDecimal.valueOf(20);

        return basePrice.add(airportPickupPrice);
    }
}
