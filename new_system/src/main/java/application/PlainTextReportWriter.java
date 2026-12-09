package application;

import domain.MonthlyReport;

import java.io.IOException;
import java.io.PrintStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;

public class PlainTextReportWriter implements ReportWriter {

    private final PrintStream out;

    public PlainTextReportWriter(PrintStream out) {
        this.out = Objects.requireNonNull(out);
    }

    @Override
    public void write(MonthlyReport report, Path file) {
        String text = String.join(System.lineSeparator(),
                "HotelHub monthly report: " + report.month(),
                "Booked room-nights : " + report.bookedRoomNights(),
                "Total room-nights  : " + report.totalRoomNights(),
                "Occupancy rate     : " + report.occupancyRate() + "%",
                "Revenue            : " + report.revenue(),
                ""
        );

        try {
            Files.writeString(file, text);
        } catch (IOException e) {
            throw new UncheckedIOException(
                    "Could not write report to " + file, e
            );
        }

        out.print(text);
        out.println("Saved to " + file.toAbsolutePath());
    }
}