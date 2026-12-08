package pricing.strategy.pricepolicy;
import java.math.BigDecimal;


public interface PricingPolicy {
    BigDecimal apply(BigDecimal subtotal, Guest guest, DateRange stay);

}
