package domain;

import errors.ValidationException;

import java.util.regex.Pattern;

public final class Email {

    private static final Pattern FORMAT =
            Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private final String value;

    public Email(String value) {
        if (value == null || !FORMAT.matcher(value.trim()).matches()) {
            throw new ValidationException("Invalid email: " + value);
        }
        this.value = value.trim().toLowerCase();
    }

    public String value() {
        return value;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Email && ((Email) o).value.equals(value);
    }

    @Override
    public int hashCode() {
        return value.hashCode();
    }

    @Override
    public String toString() {
        return value;
    }
}