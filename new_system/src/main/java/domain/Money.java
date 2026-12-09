package domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

public final class Money {

    private final BigDecimal amount;

    private Money(BigDecimal amount) {
        this.amount = amount;
    }

    public static Money ofFinal(BigDecimal raw) {
        Objects.requireNonNull(raw, "Amount is required.");
        return new Money(raw.setScale(2, RoundingMode.HALF_UP));
    }

    public BigDecimal amount() {
        return amount;
    }

    public Money add(Money other) {
        return ofFinal(amount.add(other.amount));
    }

    public Money subtract(Money other) {
        return ofFinal(amount.subtract(other.amount));
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Money && ((Money) o).amount.compareTo(amount) == 0;
    }

    @Override
    public int hashCode() {
        return amount.stripTrailingZeros().hashCode();
    }

    @Override
    public String toString() {
        return amount.toPlainString();
    }
}