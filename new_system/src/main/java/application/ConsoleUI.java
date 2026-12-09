package application;

import java.io.PrintStream;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Scanner;

public class ConsoleUI {

    // What runs when the user picks a menu option.
    // Receives the typed fields, returns the text to print.
    @FunctionalInterface
    public interface Action {
        String run(Map<String, String> fields);
    }

    private record Option(String key, String label, List<Field> fields) {
    }

    private record Field(String key, String prompt) {
    }

    private static final Field BOOKING_ID =
            new Field("bookingId", "Booking id");

    private static final List<Option> RECEPTIONIST = List.of(
            new Option("create", "Create booking", List.of(
                    new Field("name", "Guest name"),
                    new Field("email", "Email"),
                    new Field("phone", "Phone (optional)"),
                    new Field("membership", "Membership REGULAR/SILVER/GOLD"),
                    new Field("room", "Room number"),
                    new Field("checkIn", "Check-in (yyyy-MM-dd)"),
                    new Field("checkOut", "Check-out (yyyy-MM-dd)"),
                    new Field("extras",
                            "Extras, comma separated (EXTRA_BED,AIRPORT_PICKUP,LATE_CHECKOUT)"),
                    new Field("requests", "Special requests (optional)")
            )),
            new Option("pay", "Pay booking", List.of(BOOKING_ID)),
            new Option("checkin", "Check in", List.of(BOOKING_ID)),
            new Option("checkout", "Check out", List.of(BOOKING_ID)),
            new Option("cancel", "Cancel booking", List.of(BOOKING_ID)),
            new Option("noshow", "Mark no-show", List.of(BOOKING_ID)),
            new Option("undo", "Undo last action", List.of()),
            new Option("redo", "Redo", List.of()),
            new Option("list", "List bookings", List.of()),
            new Option("gateway", "Switch payment provider", List.of(
                    new Field("provider", "Provider PAYFAST/GLOBALPAY")
            ))
    );

    private static final List<Option> HOUSEKEEPING = List.of(
            new Option("tasks", "List cleaning tasks", List.of()),
            new Option("clean", "Mark room clean", List.of(
                    new Field("taskId", "Task id")
            ))
    );

    private static final List<Option> MANAGER = List.of(
            new Option("report", "Monthly report", List.of(
                    new Field("month", "Month (yyyy-MM)"),
                    new Field("file", "Output file (optional)")
            )),
            new Option("policy", "Change pricing policy", List.of(
                    new Field("policy", "Policy STANDARD/RAMADAN")
            )),
            new Option("audit", "Show audit log", List.of())
    );

    private final Scanner in;
    private final PrintStream out;
    private final Map<String, Action> actions;
    private final Runnable acceptance;

    public ConsoleUI(
            Scanner in,
            PrintStream out,
            Map<String, Action> actions,
            Runnable acceptance
    ) {
        this.in = Objects.requireNonNull(in);
        this.out = Objects.requireNonNull(out);
        this.actions = Map.copyOf(actions);
        this.acceptance = Objects.requireNonNull(acceptance);
    }

    public void run() {
        while (true) {
            out.println();
            out.println("=== HotelHub ===");
            out.println("1) Receptionist");
            out.println("2) Housekeeping");
            out.println("3) Manager");
            out.println("4) Run acceptance scenarios");
            out.println("0) Exit");

            String choice = read("Choose");
            if (choice == null || choice.equals("0")) {
                out.println("Goodbye.");
                return;
            }

            switch (choice) {
                case "1": roleMenu("Receptionist", RECEPTIONIST); break;
                case "2": roleMenu("Housekeeping", HOUSEKEEPING); break;
                case "3": roleMenu("Manager", MANAGER); break;
                case "4": acceptance.run(); break;
                default: out.println("Unknown choice.");
            }
        }
    }

    private void roleMenu(String title, List<Option> options) {
        while (true) {
            out.println();
            out.println("--- " + title + " ---");
            for (int i = 0; i < options.size(); i++) {
                out.println((i + 1) + ") " + options.get(i).label());
            }
            out.println("0) Back");

            String choice = read("Choose");
            if (choice == null || choice.equals("0")) {
                return;
            }

            try {
                int index = Integer.parseInt(choice) - 1;
                runOption(options.get(index));
            } catch (NumberFormatException | IndexOutOfBoundsException e) {
                out.println("Unknown choice.");
            }
        }
    }

    private void runOption(Option option) {
        Map<String, String> values = new LinkedHashMap<>();

        for (Field field : option.fields()) {
            String value = read(field.prompt());
            if (value == null) {
                return;
            }
            values.put(field.key(), value);
        }

        Action action = actions.get(option.key());
        if (action == null) {
            out.println("This option is not available yet.");
            return;
        }

        try {
            out.println(action.run(values));
        } catch (RuntimeException e) {
            out.println("Error: " + e.getMessage());
        }
    }

    // Returns null when input has ended.
    private String read(String prompt) {
        out.print(prompt + ": ");
        return in.hasNextLine() ? in.nextLine().trim() : null;
    }
}