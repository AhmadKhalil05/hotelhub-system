package domain;

import errors.ValidationException;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;

public final class DateRange {

    private final LocalDate checkIn;
    private final LocalDate checkOut;

    public DateRange(LocalDate in, LocalDate out) {
        if (in == null || out == null) {
            throw new ValidationException("Both dates are required.");
        }
        if (!out.isAfter(in)) {
            throw new ValidationException(
                    "Check-out must be after check-in."
            );
        }

        this.checkIn = in;
        this.checkOut = out;
    }

    public LocalDate checkIn() {
        return checkIn;
    }

    public LocalDate checkOut() {
        return checkOut;
    }

    public long nights() {
        return ChronoUnit.DAYS.between(checkIn, checkOut);
    }

    public boolean overlaps(DateRange other) {
        return checkIn.isBefore(other.checkOut)
                && other.checkIn.isBefore(checkOut);
    }

    public long nightsIn(YearMonth month) {
        LocalDate monthStart = month.atDay(1);
        LocalDate monthEnd = month.plusMonths(1).atDay(1);

        LocalDate from = checkIn.isAfter(monthStart) ? checkIn : monthStart;
        LocalDate to = checkOut.isBefore(monthEnd) ? checkOut : monthEnd;

        return from.isBefore(to) ? ChronoUnit.DAYS.between(from, to) : 0;
    }

    @Override
    public String toString() {
        return checkIn + " -> " + checkOut;
    }
}