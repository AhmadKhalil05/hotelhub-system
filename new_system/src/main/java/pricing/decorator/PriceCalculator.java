package pricing.decorator;

import java.math.BigDecimal;

public interface PriceCalculator {

    public BigDecimal subtotal( Room room,  DateRange stay);
}
