package pricing.strategy.refundpolicy;

import booking.Booking;
import domain.Money;

import java.time.LocalDate;

public class GoldRefundPolicy implements RefundPolicy {

    @Override
    public Money refund(Booking booking, LocalDate today) {
        return Money.ofFinal(booking.total().amount());
    }
}