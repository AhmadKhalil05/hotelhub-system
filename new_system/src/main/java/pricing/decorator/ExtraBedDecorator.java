package pricing.decorator;

import domain.DateRange;
import room.Room;

import java.math.BigDecimal;

public class ExtraBedDecorator extends ExtraDecorator {


    public ExtraBedDecorator(PriceCalculator inner){
        super(inner);
    }
    @Override
    public BigDecimal subtotal(Room room, DateRange stay){

        BigDecimal basePrice = inner.subtotal(room, stay);

        BigDecimal extraBedPrice = BigDecimal.valueOf(15)

                .multiply(BigDecimal.valueOf(stay.nights()));
        return basePrice.add(extraBedPrice);
    }
}
