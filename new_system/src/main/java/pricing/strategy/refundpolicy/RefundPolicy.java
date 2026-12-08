package pricing.strategy.refundpolicy;

import java.time.LocalDate;

public interface RefundPolicy {

     Money refund(Booking booking, LocalDate today);
}