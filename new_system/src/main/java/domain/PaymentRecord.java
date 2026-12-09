package domain;

import payment.PaymentGateway;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

public final class PaymentRecord {

    private final String reference;
    private final PaymentGateway provider;
    private final Money paid;
    private final Money refunded;
    private final Instant paidAt;
    private final Optional<Instant> refundedAt;

    public PaymentRecord(
            String reference,
            PaymentGateway provider,
            Money paid,
            Instant paidAt
    ) {
        this(
                reference,
                provider,
                paid,
                Money.ofFinal(BigDecimal.ZERO),
                paidAt,
                Optional.empty()
        );
    }

    private PaymentRecord(
            String reference,
            PaymentGateway provider,
            Money paid,
            Money refunded,
            Instant paidAt,
            Optional<Instant> refundedAt
    ) {
        this.reference = Objects.requireNonNull(reference);
        this.provider = Objects.requireNonNull(provider);
        this.paid = Objects.requireNonNull(paid);
        this.refunded = Objects.requireNonNull(refunded);
        this.paidAt = Objects.requireNonNull(paidAt);
        this.refundedAt = Objects.requireNonNull(refundedAt);
    }

    public String reference() {
        return reference;
    }

    public PaymentGateway provider() {
        return provider;
    }

    public Money paid() {
        return paid;
    }

    public Money refunded() {
        return refunded;
    }

    public Instant paidAt() {
        return paidAt;
    }

    public Optional<Instant> refundedAt() {
        return refundedAt;
    }

    public PaymentRecord withRefund(Money amount, Instant at) {
        Money total = refunded.add(amount);

        if (total.amount().compareTo(paid.amount()) > 0) {
            throw new IllegalArgumentException(
                    "Refund cannot exceed the paid amount."
            );
        }

        return new PaymentRecord(
                reference, provider, paid, total, paidAt, Optional.of(at)
        );
    }
}