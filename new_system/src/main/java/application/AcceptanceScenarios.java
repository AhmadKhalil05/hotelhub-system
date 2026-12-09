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

    // Replace these with the exact scenarios of Appendix A.
    // The ids must match the keys Main registers in "checks".
    private static final List<Scenario> APPENDIX_A = List.of(
            new Scenario("A1", "Paid booking -> CONFIRMED"),
            new Scenario("A2", "Overlapping booking -> RoomNotAvailableException"),
            new Scenario("A3", "Maintenance room -> RoomNotAvailableException"),
            new Scenario("A4", "Check-in PENDING -> InvalidStateTransitionException"),
            new Scenario("A5", "Check-out -> room DIRTY + 1 task"),
            new Scenario("A6", "Undo check-in -> CONFIRMED / AVAILABLE"),
            new Scenario("A7", "Cancel frees the dates for a new booking")
    );

    private static final String ROW = "%-4s %-52s %-6s %s%n";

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