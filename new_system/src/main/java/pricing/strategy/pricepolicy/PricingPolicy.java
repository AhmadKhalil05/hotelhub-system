package pricing.strategy.pricepolicy;
import domain.DateRange;
import domain.Guest;

import java.math.BigDecimal;


public interface PricingPolicy {
    BigDecimal apply(BigDecimal subtotal, Guest guest, DateRange stay);

}
