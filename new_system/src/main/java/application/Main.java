package application;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Scanner;
import java.util.function.Supplier;

public final class Main {
    private Main() {}

    public static void main(String[] args) {
        Map<String, ConsoleUI.Action> actions = Map.of();
        Map<String, Supplier<AcceptanceScenarios.Outcome>> checks = Map.of();

        AcceptanceScenarios acceptance = new AcceptanceScenarios(System.out, checks);
        try (Scanner in = new Scanner(System.in, StandardCharsets.UTF_8)) {
            ConsoleUI ui = new ConsoleUI(in, System.out, actions, acceptance::run);
            ui.run();
        }
    }
}
