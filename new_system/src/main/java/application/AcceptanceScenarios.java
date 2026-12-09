package application;

import java.io.PrintStream;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;

public class AcceptanceScenarios {

    private record Scenario(String id, String expected) {
    }

    public record Outcome(String actual, boolean passed) {
    }

    // Appendix A. The ids must match the keys Main registers in "checks".
    private static final List<Scenario> APPENDIX_A = List.of(
            new Scenario("P1", "174.00"),
            new Scenario("P2", "231.42"),
            new Scenario("P3", "1702.56"),
            new Scenario("P4", "266.22"),
            new Scenario("P5", "231.42 (unchanged)"),
            new Scenario("Y1", "CONFIRMED"),
            new Scenario("Y2", "Declined, stays PENDING"),
            new Scenario("Y3", "CONFIRMED"),
            new Scenario("R1", "174.00"),
            new Scenario("R2", "87.00"),
            new Scenario("R3", "0.00"),
            new Scenario("R4", "1702.56"),
            new Scenario("R5", "CANCELLED, no refund"),
            new Scenario("L1", "Rejected: room not available"),
            new Scenario("L2", "Accepted"),
            new Scenario("L3", "Rejected: maintenance"),
            new Scenario("L4", "Rejected: invalid state transition"),
            new Scenario("L5", "CHECKED_OUT, DIRTY, 1 task, audited"),
            new Scenario("L6", "AVAILABLE, task completed"),
            new Scenario("L7", "Email sent, no SMS"),
            new Scenario("L8", "Rejected: invalid email"),
            new Scenario("U1", "CHECKED_IN, OCCUPIED, 0 tasks"),
            new Scenario("U2", "CHECKED_OUT, DIRTY, 1 task"),
            new Scenario("U3", "Refused with reason")
    );

    private static final String ROW = "%-4s %-38s %-6s %s%n";

    private final PrintStream out;
    private final Map<String, Supplier<Outcome>> checks;

    public AcceptanceScenarios(
            PrintStream out,
            Map<String, Supplier<Outcome>> checks
    ) {
        this.out = Objects.requireNonNull(out);
        this.checks = Map.copyOf(checks);
    }

    public void run() {
        int passed = 0;

        out.printf(ROW, "ID", "EXPECTED", "RESULT", "ACTUAL");
        for (Scenario scenario : APPENDIX_A) {
            Supplier<Outcome> check = checks.get(scenario.id());
            Outcome outcome = check == null
                    ? new Outcome("no check registered", false)
                    : evaluate(check);

            if (outcome.passed()) {
                passed++;
            }
            out.printf(
                    ROW,
                    scenario.id(),
                    scenario.expected(),
                    outcome.passed() ? "PASS" : "FAIL",
                    outcome.actual()
            );
        }
        out.println(passed + "/" + APPENDIX_A.size() + " scenarios passed.");
    }

    // A check that crashes counts as a failure instead of stopping the run.
    private Outcome evaluate(Supplier<Outcome> check) {
        try {
            return check.get();
        } catch (RuntimeException e) {
            return new Outcome(
                    e.getClass().getSimpleName() + ": " + e.getMessage(),
                    false
            );
        }
    }
}