package application;

import application.AcceptanceScenarios.Outcome;
import booking.Booking;
import booking.BookingBuilder;
import booking.BookingService;
import com.thirdparty.GlobalPayGateway;
import com.thirdparty.PayFastClient;
import commands.CancelBookingCommand;
import commands.CheckInCommand;
import commands.CheckOutCommand;
import commands.CommandHistory;
import commands.CreateBookingCommand;
import domain.BookingStatus;
import domain.DateRange;
import domain.Email;
import domain.ExtraKind;
import domain.Guest;
import domain.MembershipLevel;
import domain.MonthlyReport;
import domain.RoomStatus;
import errors.ValidationException;
import events.AuditListener;
import events.BookingEventBus;
import events.EmailListener;
import events.SmsListener;
import payment.GlobalPayAdapter;
import payment.PayFastAdapter;
import payment.PaymentGateway;
import persistence.BookingRepository;
import persistence.HousekeepingRepository;
import persistence.InMemoryBookingRepository;
import persistence.InMemoryHousekeepingRepository;
import persistence.InMemoryRoomRepository;
import persistence.RoomRepository;
import pricing.AirportPickupDecorator;
import pricing.ExtraBedDecorator;
import pricing.GoldRefundPolicy;
import pricing.LateCheckoutDecorator;
import pricing.PriceCalculator;
import pricing.PricingService;
import pricing.RamadanOfferPolicy;
import pricing.RefundPolicy;
import pricing.RoomChargeCalculator;
import pricing.StandardPricingPolicy;
import pricing.StandardRefundPolicy;
import room.DoubleRoomCreator;
import room.Room;
import room.RoomCreator;
import room.RoomLoader;
import room.SingleRoomCreator;
import room.SuiteRoomCreator;

import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintStream;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Scanner;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;

public final class Main {

    private Main() {
    }

    public static void main(String[] args) throws IOException {
        Clock clock = Clock.systemDefaultZone();
        PrintStream out = System.out;

        Path roomsFile = args.length > 0
                ? Path.of(args[0])
                : Path.of("src/main/resources/rooms.txt");

        RoomRepository rooms = new InMemoryRoomRepository();
        new RoomLoader(creators(), rooms).load(roomsFile);

        Wiring app = new Wiring(rooms, clock, out);

        AcceptanceScenarios acceptance =
                new AcceptanceScenarios(out, checks());

        ConsoleUI ui = new ConsoleUI(
                new Scanner(System.in),
                out,
                actions(app),
                acceptance::run
        );

        ui.run();
    }

    // =====================================================================
    // Wiring: creates every object once and connects them.
    // =====================================================================

    private static final class Wiring {

        final RoomRepository rooms;
        final BookingRepository bookings = new InMemoryBookingRepository();
        final HousekeepingRepository tasks =
                new InMemoryHousekeepingRepository();

        final BookingEventBus events = new BookingEventBus();
        final AuditListener audit = new AuditListener();

        final PricingService pricing;
        final PaymentGateway payFast;
        final PaymentGateway globalPay;

        final BookingService bookingService;
        final HousekeepingService housekeeping;
        final ReportService reports;
        final CommandHistory history;

        Wiring(RoomRepository rooms, Clock clock, PrintStream out) {
            this.rooms = rooms;

            // Decorator: one wrapper per extra
            Map<ExtraKind, UnaryOperator<PriceCalculator>> decorators = Map.of(
                    ExtraKind.EXTRA_BED, ExtraBedDecorator::new,
                    ExtraKind.AIRPORT_PICKUP, AirportPickupDecorator::new,
                    ExtraKind.LATE_CHECKOUT, LateCheckoutDecorator::new
            );
            this.pricing = new PricingService(
                    new StandardPricingPolicy(),
                    new RoomChargeCalculator(),
                    decorators
            );

            // Adapter: two providers behind one PaymentGateway interface
            this.payFast = new PayFastAdapter(
                    new PayFastClient(), "merchant-key", "JOD", clock
            );
            this.globalPay = new GlobalPayAdapter(
                    new GlobalPayGateway(), "api-token", "JOD", clock
            );

            // Strategy: refund policy per membership level
            Map<MembershipLevel, RefundPolicy> refunds = Map.of(
                    MembershipLevel.REGULAR, new StandardRefundPolicy(),
                    MembershipLevel.SILVER, new StandardRefundPolicy(),
                    MembershipLevel.GOLD, new GoldRefundPolicy()
            );

            this.bookingService = new BookingService(
                    bookings, rooms, tasks, pricing, events, clock,
                    payFast, refunds
            );

            this.housekeeping = new HousekeepingService(tasks, rooms, clock);
            this.reports = new ReportService(
                    bookings, rooms, new PlainTextReportWriter(out), clock
            );
            this.history = new CommandHistory(audit, clock);

            // Observer: subscribers of booking events
            events.subscribe(new EmailListener(out));
            events.subscribe(new SmsListener(out));
            events.subscribe(audit);
            events.subscribe(housekeeping);
        }
    }

    private static Map<String, RoomCreator> creators() {
        return Map.of(
                "SINGLE", new SingleRoomCreator(),
                "DOUBLE", new DoubleRoomCreator(),
                "SUITE", new SuiteRoomCreator()
        );
    }

    // =====================================================================
    // Console actions: menu key -> what to do
    // =====================================================================

    private static Map<String, ConsoleUI.Action> actions(Wiring app) {
        Map<String, ConsoleUI.Action> a = new LinkedHashMap<>();
        BookingService service = app.bookingService;

        // ---------- Receptionist ----------
        a.put("create", f -> {
            String phone = value(f, "phone");
            Guest guest = new Guest(
                    value(f, "name"),
                    new Email(value(f, "email")),
                    phone.isEmpty() ? Optional.empty() : Optional.of(phone),
                    parseEnum(MembershipLevel.class, value(f, "membership"),
                            MembershipLevel.REGULAR)
            );

            BookingBuilder builder = service.newBuilder()
                    .guest(guest)
                    .room(room(app, value(f, "room")))
                    .stay(new DateRange(
                            date(value(f, "checkIn")),
                            date(value(f, "checkOut"))
                    ))
                    .requests(value(f, "requests"));

            for (String extra : value(f, "extras").split(",")) {
                if (!extra.isBlank()) {
                    builder.extra(parseEnum(ExtraKind.class, extra, null));
                }
            }

            CreateBookingCommand command =
                    new CreateBookingCommand(service, builder);
            app.history.execute(command);

            Booking created = app.bookings.find(command.bookingId())
                    .orElseThrow();
            return "Booking created: " + created.id()
                    + " | total " + created.total();
        });

        a.put("pay", f -> {
            UUID id = uuid(value(f, "bookingId"));
            service.pay(id);
            return "Paid. Booking is now " + status(app, id);
        });

        a.put("checkin", f -> {
            UUID id = uuid(value(f, "bookingId"));
            app.history.execute(new CheckInCommand(service, id));
            return "Checked in.";
        });

        a.put("checkout", f -> {
            UUID id = uuid(value(f, "bookingId"));
            app.history.execute(new CheckOutCommand(service, id));
            return "Checked out. Cleaning task created.";
        });

        a.put("cancel", f -> {
            UUID id = uuid(value(f, "bookingId"));
            app.history.execute(new CancelBookingCommand(service, id));
            Booking b = app.bookings.find(id).orElseThrow();
            return "Cancelled. Refunded: " + b.payment()
                    .map(p -> p.refunded().toString()).orElse("0.00");
        });

        a.put("noshow", f -> {
            UUID id = uuid(value(f, "bookingId"));
            service.markNoShow(id);
            return "Marked as no-show.";
        });

        a.put("undo", f -> {
            app.history.undo();
            return "Undone.";
        });

        a.put("redo", f -> {
            app.history.redo();
            return "Redone.";
        });

        a.put("list", f -> app.bookings.all().isEmpty()
                ? "No bookings."
                : app.bookings.all().stream()
                .map(Booking::toString)
                .collect(Collectors.joining(System.lineSeparator())));

        a.put("gateway", f -> {
            String provider = value(f, "provider").toUpperCase();
            if (provider.equals("PAYFAST")) {
                service.useGateway(app.payFast);
            } else if (provider.equals("GLOBALPAY")) {
                service.useGateway(app.globalPay);
            } else {
                throw new ValidationException("Unknown provider: " + provider);
            }
            return "Payment provider is now " + provider;
        });

        // ---------- Housekeeping ----------
        a.put("tasks", f -> app.housekeeping.listTasks().isEmpty()
                ? "No tasks."
                : app.housekeeping.listTasks().stream()
                .map(t -> t.id() + " | room " + t.roomNumber()
                          + " | " + (t.completed() ? "DONE" : "OPEN"))
                .collect(Collectors.joining(System.lineSeparator())));

        a.put("clean", f -> {
            app.housekeeping.markClean(uuid(value(f, "taskId")));
            return "Room cleaned and available.";
        });

        // ---------- Manager ----------
        a.put("report", f -> {
            YearMonth month;
            try {
                month = YearMonth.parse(value(f, "month"));
            } catch (DateTimeParseException e) {
                throw new ValidationException("Month must be yyyy-MM.");
            }
            String file = value(f, "file");
            Path path = Path.of(file.isEmpty() ? "report-" + month + ".txt" : file);

            MonthlyReport report = app.reports.generate(month);
            app.reports.publish(report, path);
            return "Report done.";
        });

        a.put("policy", f -> {
            String policy = value(f, "policy").toUpperCase();
            if (policy.equals("STANDARD")) {
                app.pricing.usePolicy(new StandardPricingPolicy());
            } else if (policy.equals("RAMADAN")) {
                app.pricing.usePolicy(new RamadanOfferPolicy());
            } else {
                throw new ValidationException("Unknown policy: " + policy);
            }
            return "Pricing policy is now " + policy;
        });

        a.put("audit", f -> app.audit.entries().isEmpty()
                ? "Audit log is empty."
                : String.join(System.lineSeparator(), app.audit.entries()));

        return a;
    }

    // =====================================================================
    // Acceptance checks (each one runs on a fresh, silent system)
    // =====================================================================

    private static final Clock TEST_CLOCK = Clock.fixed(
            Instant.parse("2026-01-10T09:00:00Z"), ZoneOffset.UTC
    );
    private static final LocalDate DAY_1 = LocalDate.of(2026, 1, 10);
    private static final LocalDate DAY_4 = LocalDate.of(2026, 1, 13);

    private static Map<String, Supplier<Outcome>> checks() {
        Map<String, Supplier<Outcome>> c = new LinkedHashMap<>();

        c.put("A1", () -> {
            Wiring w = testSystem();
            UUID id = book(w, 101);
            w.bookingService.pay(id);
            BookingStatus s = status(w, id);
            return new Outcome(s.toString(), s == BookingStatus.CONFIRMED);
        });

        c.put("A2", () -> {
            Wiring w = testSystem();
            book(w, 101);
            return expectError(() -> book(w, 101), "RoomNotAvailableException");
        });

        c.put("A3", () -> expectError(
                () -> book(testSystem(), 302), "RoomNotAvailableException"));

        c.put("A4", () -> {
            Wiring w = testSystem();
            UUID id = book(w, 101);
            return expectError(
                    () -> w.bookingService.checkIn(id),
                    "InvalidStateTransitionException"
            );
        });

        c.put("A5", () -> {
            Wiring w = testSystem();
            UUID id = book(w, 101);
            w.bookingService.pay(id);
            w.history.execute(new CheckInCommand(w.bookingService, id));
            w.history.execute(new CheckOutCommand(w.bookingService, id));
            RoomStatus room = w.rooms.find(101).orElseThrow().status();
            long open = w.housekeeping.listTasks().stream()
                    .filter(t -> !t.completed()).count();
            return new Outcome(
                    room + ", " + open + " task",
                    room == RoomStatus.DIRTY && open == 1
            );
        });

        c.put("A6", () -> {
            Wiring w = testSystem();
            UUID id = book(w, 101);
            w.bookingService.pay(id);
            w.history.execute(new CheckInCommand(w.bookingService, id));
            w.history.undo();
            BookingStatus s = status(w, id);
            RoomStatus room = w.rooms.find(101).orElseThrow().status();
            return new Outcome(
                    s + " / " + room,
                    s == BookingStatus.CONFIRMED && room == RoomStatus.AVAILABLE
            );
        });

        c.put("A7", () -> {
            Wiring w = testSystem();
            UUID first = book(w, 101);
            w.bookingService.pay(first);
            w.history.execute(new CancelBookingCommand(w.bookingService, first));
            book(w, 101);
            return new Outcome("second booking accepted", true);
        });

        return c;
    }

    private static Wiring testSystem() {
        RoomRepository rooms = new InMemoryRoomRepository();
        rooms.save(new SingleRoomCreator().create(101, RoomStatus.AVAILABLE));
        rooms.save(new SuiteRoomCreator().create(302, RoomStatus.MAINTENANCE));

        PrintStream silent = new PrintStream(OutputStream.nullOutputStream());
        return new Wiring(rooms, TEST_CLOCK, silent);
    }

    private static UUID book(Wiring w, int roomNumber) {
        Guest guest = new Guest(
                "Test Guest",
                new Email("guest@example.com"),
                Optional.empty(),
                MembershipLevel.REGULAR
        );
        BookingBuilder builder = w.bookingService.newBuilder()
                .guest(guest)
                .room(w.rooms.find(roomNumber).orElseThrow())
                .stay(new DateRange(DAY_1, DAY_4));

        CreateBookingCommand command =
                new CreateBookingCommand(w.bookingService, builder);
        w.history.execute(command);
        return command.bookingId();
    }

    private static Outcome expectError(Runnable action, String expected) {
        try {
            action.run();
            return new Outcome("no error", false);
        } catch (RuntimeException e) {
            String actual = e.getClass().getSimpleName();
            return new Outcome(actual, actual.equals(expected));
        }
    }

    // =====================================================================
    // Small parsing helpers: bad input -> ValidationException
    // =====================================================================

    private static String value(Map<String, String> fields, String key) {
        String v = fields.get(key);
        return v == null ? "" : v.trim();
    }

    private static UUID uuid(String raw) {
        try {
            return UUID.fromString(raw);
        } catch (IllegalArgumentException e) {
            throw new ValidationException("Invalid id: " + raw);
        }
    }

    private static LocalDate date(String raw) {
        try {
            return LocalDate.parse(raw);
        } catch (DateTimeParseException e) {
            throw new ValidationException("Date must be yyyy-MM-dd: " + raw);
        }
    }

    private static Room room(Wiring app, String raw) {
        int number;
        try {
            number = Integer.parseInt(raw);
        } catch (NumberFormatException e) {
            throw new ValidationException("Invalid room number: " + raw);
        }
        return app.rooms.find(number).orElseThrow(
                () -> new ValidationException("No room with number " + number)
        );
    }

    private static <E extends Enum<E>> E parseEnum(
            Class<E> type,
            String raw,
            E fallback
    ) {
        if (raw == null || raw.isBlank()) {
            if (fallback != null) {
                return fallback;
            }
            throw new ValidationException(type.getSimpleName() + " is required.");
        }
        try {
            return Enum.valueOf(type, raw.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new ValidationException(
                    "Unknown " + type.getSimpleName() + ": " + raw
            );
        }
    }

    private static BookingStatus status(Wiring app, UUID id) {
        return app.bookings.find(id).orElseThrow().status();
    }
}