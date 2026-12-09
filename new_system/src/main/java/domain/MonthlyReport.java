package domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.util.Objects;

public final class MonthlyReport {

    private final YearMonth month;
    private final long bookedRoomNights;
    private final long totalRoomNights;
    private final BigDecimal occupancyRate;
    private final Money revenue;

    public MonthlyReport(
            YearMonth month,
            long bookedRoomNights,
            long totalRoomNights,
            Money revenue
    ) {
        this.month = Objects.requireNonNull(month);
        this.bookedRoomNights = bookedRoomNights;
        this.totalRoomNights = totalRoomNights;
        this.revenue = Objects.requireNonNull(revenue);
        this.occupancyRate = totalRoomNights == 0
                ? BigDecimal.ZERO.setScale(2)
                : BigDecimal.valueOf(bookedRoomNights)
                .multiply(BigDecimal.valueOf(100))
                .divide(
                        BigDecimal.valueOf(totalRoomNights),
                        2,
                        RoundingMode.HALF_UP
                );
    }

    public YearMonth month() {
        return month;
    }

    public long bookedRoomNights() {
        return bookedRoomNights;
    }

    public long totalRoomNights() {
        return totalRoomNights;
    }

    public BigDecimal occupancyRate() {
        return occupancyRate;
    }

    public Money revenue() {
        return revenue;
    }
}