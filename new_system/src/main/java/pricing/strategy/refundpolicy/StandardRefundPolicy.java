package pricing.strategy.refundpolicy;

import booking.Booking;
import domain.Money;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public class StandardRefundPolicy implements RefundPolicy {

    @Override
    public Money refund(Booking booking, LocalDate today) {

        long daysUntilCheckIn = ChronoUnit.DAYS.between(
                today, booking.stay().checkIn()
        );

        BigDecimal refundPercentage;

        if (daysUntilCheckIn >= 7) {
            refundPercentage = BigDecimal.ONE;
        } else if (daysUntilCheckIn >= 2) {
            refundPercentage = BigDecimal.valueOf(0.50);
        } else {
            refundPercentage = BigDecimal.ZERO;
        }

        BigDecimal refundAmount = booking.total().amount()
                .multiply(refundPercentage);

        refundAmount = refundAmount.setScale(2, RoundingMode.HALF_UP);

        return Money.ofFinal(refundAmount);
    }
}