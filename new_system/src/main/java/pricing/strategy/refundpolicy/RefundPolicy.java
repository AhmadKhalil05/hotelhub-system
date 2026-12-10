package pricing.strategy.refundpolicy;

import booking.Booking;
import domain.Money;

import java.time.LocalDate;

public interface RefundPolicy {

     Money refund(Booking booking, LocalDate today);
}