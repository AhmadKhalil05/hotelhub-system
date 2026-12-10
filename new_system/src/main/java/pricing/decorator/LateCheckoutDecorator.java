package pricing.decorator;

import domain.DateRange;
import room.Room;

import java.math.BigDecimal;

public class LateCheckoutDecorator extends ExtraDecorator {
    public LateCheckoutDecorator(PriceCalculator inner) {
        super(inner);
    }
    @Override
    public BigDecimal subtotal(Room room, DateRange stay) {
        BigDecimal basePrice = inner.subtotal(room, stay);

        BigDecimal lateCheckoutPrice =  BigDecimal.valueOf(25);
        return basePrice.add(lateCheckoutPrice);
    }
    }
