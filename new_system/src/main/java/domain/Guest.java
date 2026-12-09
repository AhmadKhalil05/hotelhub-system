package domain;

import errors.ValidationException;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public final class Guest {

    private final UUID id;
    private final String name;
    private final Email email;
    private final Optional<String> phone;
    private final MembershipLevel membership;

    public Guest(
            String name,
            Email email,
            Optional<String> phone,
            MembershipLevel membership
    ) {
        if (name == null || name.isBlank()) {
            throw new ValidationException("Guest name is required.");
        }

        this.id = UUID.randomUUID();
        this.name = name.trim();
        this.email = Objects.requireNonNull(email, "Email is required.");
        this.phone = Objects.requireNonNull(phone);
        this.membership = Objects.requireNonNull(
                membership,
                "Membership level is required."
        );
    }

    public UUID id() {
        return id;
    }

    public String name() {
        return name;
    }

    public Email email() {
        return email;
    }

    public Optional<String> phone() {
        return phone;
    }

    public MembershipLevel membership() {
        return membership;
    }
}