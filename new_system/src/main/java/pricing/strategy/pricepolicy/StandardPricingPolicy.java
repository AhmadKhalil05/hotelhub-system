package pricing.strategy.pricepolicy;

import domain.DateRange;
import domain.Guest;

import java.math.BigDecimal;

public class StandardPricingPolicy implements PricingPolicy {

    @Override
    public BigDecimal apply(BigDecimal subtotal, Guest guest, DateRange stay) {

        BigDecimal total = subtotal;

        int checkInMonth = stay.checkIn().getMonthValue();

        if (checkInMonth == 7 || checkInMonth == 8) {
            total = total.multiply(BigDecimal.valueOf(1.20));
        }

        if (stay.nights() >= 7) {
            total = total.multiply(BigDecimal.valueOf(0.90));
        }

        switch (guest.membership()) {
            case SILVER:
                total = total.multiply(BigDecimal.valueOf(0.95));
                break;

            case GOLD:
                total = total.multiply(BigDecimal.valueOf(0.90));
                break;

            case REGULAR:
                break;
        }

        return total;
    }
}