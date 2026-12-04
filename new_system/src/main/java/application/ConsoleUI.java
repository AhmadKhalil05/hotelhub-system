package application;

import java.io.PrintStream;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

public final class ConsoleUI {
    @FunctionalInterface
    public interface Action {
        String run(Map<String, String> fields);
    }

    private record Field(String key, String prompt) {}

    private record Option(String key, String label, List<Field> fields) {}

    private static final Field BOOKING_ID = new Field("bookingId", "Booking ID");

    private static final List<Option> RECEPTIONIST = List.of(
            option("rooms.list", "List rooms"),
            option("booking.create", "Create booking",
                    new Field("name", "Guest name"),
                    new Field("email", "Guest email"),
                    new Field("phone", "Phone (optional)"),
                    new Field("membership", "Membership (REGULAR, SILVER, GOLD)"),
                    new Field("roomNumber", "Room number"),
                    new Field("checkIn", "Check-in (YYYY-MM-DD)"),
                    new Field("checkOut", "Check-out (YYYY-MM-DD)"),
                    new Field("extras", "Extras (comma-separated EXTRA_BED, AIRPORT_PICKUP, LATE_CHECKOUT, or blank)"),
                    new Field("requests", "Special requests (optional)")),
            option("booking.view", "View booking", BOOKING_ID),
            option("booking.pay", "Pay booking", BOOKING_ID),
            option("booking.checkIn", "Check in", BOOKING_ID),
            option("booking.checkOut", "Check out", BOOKING_ID),
            option("booking.cancel", "Cancel booking", BOOKING_ID),
            option("booking.noShow", "Mark no-show", BOOKING_ID),
            option("history.undo", "Undo"),
            option("history.redo", "Redo")
    );

    private static final List<Option> HOUSEKEEPING = List.of(
            option("tasks.list", "List cleaning tasks"),
            option("tasks.clean", "Complete cleaning", new Field("taskId", "Task ID"))
    );

    private static final List<Option> MANAGER = List.of(
            option("pricing.switch", "Change pricing policy",
                    new Field("policy", "Policy (STANDARD or RAMADAN)")),
            option("payment.switch", "Change payment provider",
                    new Field("provider", "Provider (PAYFAST or GLOBALPAY)")),
            option("report.monthly", "Generate and export monthly report",
                    new Field("month", "Report month (YYYY-MM)"),
                    new Field("file", "Text file path (optional)"))
    );

    private final Scanner in;
    private final PrintStream out;
    private final Map<String, Action> actions;
    private final Runnable acceptance;

    public ConsoleUI(Scanner in, PrintStream out, Map<String, Action> actions, Runnable acceptance) {
        this.in = in;
        this.out = out;
        this.actions = Map.copyOf(actions);
        this.acceptance = acceptance;
    }

    public void run() {
        while (true) {
            out.println("\nHotelHub");
            out.println("1. Receptionist");
            out.println("2. Housekeeping");
            out.println("3. Manager");
            out.println("4. Run acceptance scenarios");
            out.println("0. Exit");

            switch (readChoice(4)) {
                case 1 -> roleMenu("Receptionist", RECEPTIONIST);
                case 2 -> roleMenu("Housekeeping", HOUSEKEEPING);
                case 3 -> roleMenu("Manager", MANAGER);
                case 4 -> acceptance.run();
                case 0, -1 -> {
                    return;
                }
            }
        }
    }

    private void roleMenu(String title, List<Option> options) {
        while (true) {
            out.println("\n" + title);
            for (int i = 0; i < options.size(); i++) {
                out.printf("%d. %s%n", i + 1, options.get(i).label());
            }
            out.println("0. Back");

            int selection = readChoice(options.size());
            if (selection <= 0) {
                return;
            }
            runOption(options.get(selection - 1));
        }
    }

    private void runOption(Option option) {
        Action action = actions.get(option.key());
        if (action == null) {
            out.println(option.label() + " is awaiting service connection.");
            return;
        }

        Map<String, String> fields = new LinkedHashMap<>();
        for (Field field : option.fields()) {
            String value = readLine(field.prompt());
            if (value == null) {
                return;
            }
            fields.put(field.key(), value);
        }

        try {
            String message = action.run(Map.copyOf(fields));
            if (message != null && !message.isBlank()) {
                out.println(message);
            }
        } catch (RuntimeException error) {
            String message = error.getMessage();
            out.println(message == null || message.isBlank()
                    ? "The action could not be completed."
                    : "Action failed: " + message);
        }
    }

    private int readChoice(int highestChoice) {
        while (true) {
            String input = readLine("Choose an option");
            if (input == null) {
                return -1;
            }
            try {
                int choice = Integer.parseInt(input);
                if (choice >= 0 && choice <= highestChoice) {
                    return choice;
                }
            } catch (NumberFormatException ignored) {
                // The prompt below also covers an out-of-range number.
            }
            out.printf("Enter a number from 0 to %d.%n", highestChoice);
        }
    }

    private String readLine(String prompt) {
        out.print(prompt + ": ");
        out.flush();
        return in.hasNextLine() ? in.nextLine().strip() : null;
    }

    private static Option option(String key, String label, Field... fields) {
        return new Option(key, label, List.of(fields));
    }
}
