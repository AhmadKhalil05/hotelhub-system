package application;

import java.io.PrintStream;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;

public final class AcceptanceScenarios {
    public record Outcome(String actual, boolean passed) {
        public Outcome {
            Objects.requireNonNull(actual, "actual");
        }
    }

    private record Scenario(String id, String expected) {}

    private static final List<Scenario> APPENDIX_A = List.of(
            new Scenario("P1", "174.00"),
            new Scenario("P2", "231.42"),
            new Scenario("P3", "1702.56"),
            new Scenario("P4", "266.22"),
            new Scenario("P5", "231.42 after changing the policy"),
            new Scenario("Y1", "PayFast accepts the payment. CONFIRMED."),
            new Scenario("Y2", "GlobalPay declines 3784.50. PENDING. Clear message."),
            new Scenario("Y3", "PayFast accepts the retry on the same booking. CONFIRMED."),
            new Scenario("R1", "174.00 refund (100%)"),
            new Scenario("R2", "87.00 refund (50%)"),
            new Scenario("R3", "0.00 refund (0%)"),
            new Scenario("R4", "1702.56 GOLD refund (100%)"),
            new Scenario("R5", "CANCELLED. No payment to refund."),
            new Scenario("L1", "Rejected. Room 201 has overlapping dates."),
            new Scenario("L2", "Accepted. Room 201 can turn over on 13 March."),
            new Scenario("L3", "Room 302 rejected with a maintenance message."),
            new Scenario("L4", "PENDING check-in rejected as an invalid transition."),
            new Scenario("L5", "CHECKED_OUT. DIRTY. Task created. Each step notified and audited."),
            new Scenario("L6", "Room AVAILABLE. Cleaning task completed."),
            new Scenario("L7", "Confirmation email sent. No SMS without a phone."),
            new Scenario("L8", "Email ahmad.mail.com rejected."),
            new Scenario("U1", "CHECKED_IN. OCCUPIED. Cleaning task removed."),
            new Scenario("U2", "CHECKED_OUT. DIRTY. Cleaning task recreated."),
            new Scenario("U3", "Undo refused. The 174.00 refund already went through.")
    );

    private static final String ROW = "%-3s | %-7s | %-66s | %s%n";

    private final PrintStream out;
    private final Map<String, Supplier<Outcome>> checks;

    public AcceptanceScenarios(PrintStream out, Map<String, Supplier<Outcome>> checks) {
        this.out = out;
        this.checks = Map.copyOf(checks);
    }

    public void run() {
        int executed = 0;
        int passed = 0;

        out.println("\nHotelHub acceptance scenarios");
        out.printf(ROW, "ID", "Status", "Expected", "Actual");
        for (Scenario scenario : APPENDIX_A) {
            Supplier<Outcome> check = checks.get(scenario.id());
            if (check == null) {
                out.printf(ROW, scenario.id(), "NOT RUN", scenario.expected(), "Awaiting scenario connection");
                continue;
            }

            Outcome outcome = evaluate(check);
            executed++;
            if (outcome.passed()) {
                passed++;
            }
            out.printf(ROW, scenario.id(), outcome.passed() ? "PASS" : "FAIL", scenario.expected(), outcome.actual());
        }
        out.printf("%n%d passed, %d failed, %d not run.%n", passed, executed - passed, APPENDIX_A.size() - executed);
    }

    private Outcome evaluate(Supplier<Outcome> check) {
        try {
            return Objects.requireNonNull(check.get(), "The scenario returned no outcome");
        } catch (RuntimeException | AssertionError error) {
            String message = error.getMessage();
            String details = message == null || message.isBlank() ? error.getClass().getSimpleName() : message;
            return new Outcome("Unexpected error: " + details, false);
        }
    }
}
