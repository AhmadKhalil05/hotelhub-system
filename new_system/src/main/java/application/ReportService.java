package application;

import booking.Booking;
import domain.BookingStatus;
import domain.Money;
import domain.MonthlyReport;
import domain.PaymentRecord;
import persistence.BookingRepository;
import persistence.RoomRepository;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.Clock;
import java.time.YearMonth;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

public class ReportService {

    // Bookings whose nights count as "sold".
    private static final Set<BookingStatus> OCCUPYING = EnumSet.of(
            BookingStatus.CONFIRMED,
            BookingStatus.CHECKED_IN,
            BookingStatus.CHECKED_OUT
    );

    private final BookingRepository bookings;
    private final RoomRepository rooms;
    private final ReportWriter writer;
    private final Clock clock;

    public ReportService(
            BookingRepository bookings,
            RoomRepository rooms,
            ReportWriter writer,
            Clock clock
    ) {
        this.bookings = Objects.requireNonNull(bookings);
        this.rooms = Objects.requireNonNull(rooms);
        this.writer = Objects.requireNonNull(writer);
        this.clock = Objects.requireNonNull(clock);
    }

    public MonthlyReport generate(YearMonth month) {
        long booked = 0;
        Money revenue = Money.ofFinal(BigDecimal.ZERO);
        Money refunds = Money.ofFinal(BigDecimal.ZERO);

        for (Booking b : bookings.all()) {
            if (OCCUPYING.contains(b.status())) {
                booked += b.stay().nightsIn(month);
            }

            // Revenue is assigned to the month of check-in.
            if (!YearMonth.from(b.stay().checkIn()).equals(month)) {
                continue;
            }
            if (OCCUPYING.contains(b.status())) {
                revenue = revenue.add(b.total());
            }
            if (b.payment().isPresent()) {
                refunds = refunds.add(b.payment().get().refunded());
            }
        }

        long total = (long) rooms.all().size() * month.lengthOfMonth();

        return new MonthlyReport(month, booked, total, revenue.subtract(refunds));
    }

    public void publish(MonthlyReport report, Path file) {
        writer.write(report, file);
    }
}