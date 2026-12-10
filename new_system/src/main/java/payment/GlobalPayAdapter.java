
package payment;

import com.thirdparty.GlobalPayGateway;

import java.time.Clock;
import java.util.UUID;

public class GlobalPayAdapter implements PaymentGateway {

    private final GlobalPayGateway gateway;
    private final String apiToken;
    private final String currency;
    private final Clock clock;

    public GlobalPayAdapter(
            GlobalPayGateway gateway,
            String apiToken,
            String currency,
            Clock clock) {

        this.gateway = gateway;
        this.apiToken = apiToken;
        this.currency = currency;
        this.clock = clock;
    }

    @Override
    public PaymentRecord charge(Money amount, UUID bookingId) {

        try {
            String reference = gateway.charge(
                    apiToken,
                    amount.amount(),
                    currency,
                    bookingId.toString()
            );

            return new PaymentRecord(
                    reference,
                    this,
                    amount,
                    Money.ofFinal(java.math.BigDecimal.ZERO),
                    clock.instant(),
                    java.util.Optional.empty()
            );

        } catch (GlobalPayGateway.GlobalPayException e) {
            throw new PaymentException(e.getMessage());
        }
    }

    @Override
    public void refund(PaymentRecord payment, Money amount) {

        try {
            gateway.refund(
                    apiToken,
                    payment.reference(),
                    amount.amount()
            );

        } catch (GlobalPayGateway.GlobalPayException e) {
            throw new PaymentException(e.getMessage());
        }
    }
}
