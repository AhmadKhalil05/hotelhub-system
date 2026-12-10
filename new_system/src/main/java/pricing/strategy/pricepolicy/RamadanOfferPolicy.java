package pricing.strategy.pricepolicy;

import domain.DateRange;
import domain.Guest;

import java.math.BigDecimal;

public class RamadanOfferPolicy implements PricingPolicy {

    @Override
    public BigDecimal apply(BigDecimal subtotal, Guest guest, DateRange stay) {

        return subtotal.multiply(BigDecimal.valueOf(0.85));
    }
}