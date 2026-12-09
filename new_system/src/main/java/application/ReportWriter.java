package application;

import domain.MonthlyReport;

import java.nio.file.Path;

public interface ReportWriter {

    void write(MonthlyReport report, Path file);
}