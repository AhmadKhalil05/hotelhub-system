package payment;

import java.util.UUID;

public interface PaymentGateway {

    PaymentRecord charge(Money amount, UUID bookingId);

    void refund(PaymentRecord payment, Money amount);
}