package pricing.decorator;

import java.math.BigDecimal;

abstract class ExtraDecorator implements PriceCalculator {

    protected final PriceCalculator inner;

    protected ExtraDecorator(PriceCalculator inner) {
      this.inner = inner;
    }

    @Override
    abstract public BigDecimal subtotal(Room room, DateRange stay) ;


}
