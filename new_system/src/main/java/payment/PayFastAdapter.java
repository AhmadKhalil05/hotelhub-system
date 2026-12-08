
package payment;

import com.thirdparty.PayFastClient;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.util.UUID;

public class PayFastAdapter implements PaymentGateway {

    private final PayFastClient client;
    private final String merchantKey;
    private final String currency;
    private final Clock clock;

    public PayFastAdapter(
            PayFastClient client,
            String merchantKey,
            String currency,
            Clock clock) {

        this.client = client;
        this.merchantKey = merchantKey;
        this.currency = currency;
        this.clock = clock;
    }

    @Override
    public PaymentRecord charge(Money amount, UUID bookingId) {

        long amountInCents = amount.amount()
                .multiply(BigDecimal.valueOf(100))
                .setScale(0, RoundingMode.HALF_UP)
                .longValueExact();

        int result = client.makeTxn(
                merchantKey,
                amountInCents,
                currency
        );

        if (result != 0) {
            throw new PaymentException(
                    "PayFast payment failed. Error code: " + result
            );
        }

        return new PaymentRecord(
                "PF-" + bookingId,
                this,
                amount,
                Money.ofFinal(BigDecimal.ZERO),
                clock.instant(),
                java.util.Optional.empty()
        );
    }

    @Override
    public void refund(PaymentRecord payment, Money amount) {

        long amountInCents = amount.amount()
                .multiply( BigDecimal.valueOf(100))
                .setScale(0, RoundingMode.HALF_UP)
                .longValueExact();

        int result = client.reverseTxn(
                merchantKey,
                amountInCents
        );

        if (result != 0) {
            throw new PaymentException(
                    "PayFast refund failed. Error code: " + result
            );
        }
    }
}
