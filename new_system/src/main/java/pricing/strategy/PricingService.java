
package pricing.strategy;

import pricing.decorator.*;
import pricing.strategy.pricepolicy.PricingPolicy;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;
import java.util.function.UnaryOperator;

public class PricingService {

    private PricingPolicy activePolicy;

    private final PriceCalculator base;

    private final Map<ExtraKind, UnaryOperator<PriceCalculator>> decorators;

    private static final BigDecimal VAT = BigDecimal.valueOf(1.16);

    public PricingService(PricingPolicy activePolicy) {
        this.activePolicy = activePolicy;

        this.base = new RoomChargeCalculator();

        this.decorators = new EnumMap<>(ExtraKind.class);

        decorators.put(ExtraKind.EXTRA_BED, ExtraBedDecorator::new);
        decorators.put(ExtraKind.AIRPORT_PICKUP, AirportPickupDecorator::new);
        decorators.put(ExtraKind.LATE_CHECKOUT, LateCheckoutDecorator::new);
    }

    public Money quote(Guest guest, Room room, DateRange stay,
                       Set<ExtraKind> extras) {

        //  Start with the base room calculator
        PriceCalculator calculator = base;

        //  Apply selected decorators
        for (ExtraKind extra : extras) {
            UnaryOperator<PriceCalculator> decorator = decorators.get(extra);

            if (decorator == null) {
                throw new IllegalArgumentException(
                        "Unsupported extra: " + extra
                );
            }

            calculator = decorator.apply(calculator);
        }

        //  Calculate subtotal (room + extras)
        BigDecimal subtotal = calculator.subtotal(room, stay);

        //  Apply active pricing policy
        BigDecimal adjustedPrice = activePolicy.apply(
                subtotal, guest, stay
        );

        //  Apply VAT
        BigDecimal finalPrice = adjustedPrice.multiply(VAT);

        // Round final result to 2 decimal places
        finalPrice = finalPrice.setScale(2, RoundingMode.HALF_UP);

        //  Return Money object
        return Money.ofFinal(finalPrice);
    }

    public void usePolicy(PricingPolicy policy) {
        if (policy == null) {
            throw new IllegalArgumentException(
                    "Pricing policy cannot be null"
            );
        }

        this.activePolicy = policy;
    }
}
