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
import domain.HousekeepingTask;
import domain.MembershipLevel;
import domain.MonthlyReport;
import domain.RoomStatus;
import errors.InvalidStateTransitionException;
import errors.PaymentException;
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
import pricing.decorator.AirportPickupDecorator;
import pricing.decorator.ExtraBedDecorator;
import pricing.strategy.refundpolicy.GoldRefundPolicy;
import pricing.decorator.LateCheckoutDecorator;
import pricing.decorator.PriceCalculator;
import pricing.strategy.pricepolicy.PricingPolicy;
import pricing.strategy.PricingService;
import pricing.strategy.pricepolicy.RamadanOfferPolicy;
import pricing.strategy.refundpolicy.RefundPolicy;
import pricing.decorator.RoomChargeCalculator;
import pricing.strategy.pricepolicy.StandardPricingPolicy;
import pricing.strategy.refundpolicy.StandardRefundPolicy;
import room.DoubleRoomCreator;
import room.Room;
import room.RoomCreator;
import room.RoomLoader;
import room.SingleRoomCreator;
import room.SuiteRoomCreator;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintStream;
import java.nio.file.Path;
import java.time.Clock;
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
        final Map<String, PricingPolicy> policies;
        final Map<String, PaymentGateway> gateways;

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

            // Strategy: pricing policies the manager can switch between
            this.policies = Map.of(
                    "STANDARD", new StandardPricingPolicy(),
                    "RAMADAN", new RamadanOfferPolicy()
            );
            this.pricing = new PricingService(
                    policies.get("STANDARD"),
                    new RoomChargeCalculator(),
                    decorators
            );

            // Adapter: two providers behind one PaymentGateway interface
            PaymentGateway payFast = new PayFastAdapter(
                    new PayFastClient(), "merchant-key", "JOD", clock
            );
            PaymentGateway globalPay = new GlobalPayAdapter(
                    new GlobalPayGateway(), "api-token", "JOD", clock
            );
            this.gateways = Map.of(
                    "PAYFAST", payFast,
                    "GLOBALPAY", globalPay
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
            return "Cancelled. Refunded: " + refunded(b);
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
            String name = value(f, "provider").toUpperCase();
            PaymentGateway gateway = app.gateways.get(name);
            if (gateway == null) {
                throw new ValidationException(
                        "Unknown provider: " + name
                                + ". Choose one of " + app.gateways.keySet()
                );
            }
            service.useGateway(gateway);
            return "Payment provider is now " + name;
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
            String name = value(f, "policy").toUpperCase();
            PricingPolicy policy = app.policies.get(name);
            if (policy == null) {
                throw new ValidationException(
                        "Unknown policy: " + name
                                + ". Choose one of " + app.policies.keySet()
                );
            }
            app.pricing.usePolicy(policy);
            return "Pricing policy is now " + name;
        });

        a.put("audit", f -> app.audit.entries().isEmpty()
                ? "Audit log is empty."
                : String.join(System.lineSeparator(), app.audit.entries()));

        return a;
    }

    // =====================================================================
    // Acceptance checks: Appendix A (each runs on a fresh system)
    // =====================================================================

    private static Map<String, Supplier<Outcome>> checks() {
        Map<String, Supplier<Outcome>> c = new LinkedHashMap<>();
        MembershipLevel REG = MembershipLevel.REGULAR;
        MembershipLevel SIL = MembershipLevel.SILVER;

        // ---------- Pricing ----------
        c.put("P1", () -> is(book(sys("2026-03-01"), REG, 101,
                "2026-03-10", "2026-03-13").total().toString(), "174.00"));

        c.put("P2", () -> is(book(sys("2026-11-01"), SIL, 201,
                "2026-11-05", "2026-11-07", ExtraKind.EXTRA_BED)
                .total().toString(), "231.42"));

        c.put("P3", () -> is(p3(sys("2026-06-01")).total().toString(), "1702.56"));

        c.put("P4", () -> {
            Wiring w = sys("2026-02-01");
            w.pricing.usePolicy(w.policies.get("RAMADAN"));
            return is(book(w, REG, 201, "2026-02-15", "2026-02-18")
                    .total().toString(), "266.22");
        });

        c.put("P5", () -> {
            Wiring w = sys("2026-11-01");
            Booking p2 = book(w, SIL, 201, "2026-11-05", "2026-11-07",
                    ExtraKind.EXTRA_BED);
            w.pricing.usePolicy(w.policies.get("RAMADAN"));
            String total = w.bookings.find(p2.id()).orElseThrow().total().toString();
            return new Outcome(total + " (unchanged)", total.equals("231.42"));
        });

        // ---------- Payments ----------
        c.put("Y1", () -> {
            Wiring w = sys("2026-03-01");
            w.bookingService.useGateway(w.gateways.get("PAYFAST"));
            Booking b = book(w, REG, 101, "2026-03-10", "2026-03-13");
            w.bookingService.pay(b.id());
            return is(b.status().toString(), "CONFIRMED");
        });

        c.put("Y2", () -> {
            Wiring w = sys("2026-10-01");
            Booking b = book(w, REG, 301, "2026-11-01", "2026-11-21");
            w.bookingService.useGateway(w.gateways.get("GLOBALPAY"));
            try {
                w.bookingService.pay(b.id());
                return new Outcome("paid (should be declined)", false);
            } catch (PaymentException e) {
                return new Outcome("Declined, " + b.status() + ": " + e.getMessage(),
                        b.status() == BookingStatus.PENDING);
            }
        });

        c.put("Y3", () -> {
            Wiring w = sys("2026-10-01");
            Booking b = book(w, REG, 301, "2026-11-01", "2026-11-21");
            w.bookingService.useGateway(w.gateways.get("GLOBALPAY"));
            try {
                w.bookingService.pay(b.id());
            } catch (PaymentException ignored) {
                // expected: over the GlobalPay limit
            }
            w.bookingService.useGateway(w.gateways.get("PAYFAST"));
            w.bookingService.pay(b.id());
            return is(b.status().toString(), "CONFIRMED");
        });

        // ---------- Refunds (P1 paid, check-in 10 March) ----------
        c.put("R1", () -> is(cancelP1On("2026-03-01"), "174.00"));
        c.put("R2", () -> is(cancelP1On("2026-03-06"), "87.00"));
        c.put("R3", () -> is(cancelP1On("2026-03-09"), "0.00"));

        c.put("R4", () -> {
            Wiring w = sys("2026-06-30");
            Booking b = p3(w);
            w.bookingService.pay(b.id());
            w.history.execute(new CancelBookingCommand(w.bookingService, b.id()));
            return is(refunded(b), "1702.56");
        });

        c.put("R5", () -> {
            Wiring w = sys("2026-03-01");
            Booking b = book(w, REG, 101, "2026-03-10", "2026-03-13");
            w.history.execute(new CancelBookingCommand(w.bookingService, b.id()));
            return new Outcome(b.status() + ", refund " + refunded(b),
                    b.status() == BookingStatus.CANCELLED && b.payment().isEmpty());
        });

        // ---------- Rooms, lifecycle ----------
        c.put("L1", () -> {
            Wiring w = sys("2026-03-01");
            book(w, REG, 201, "2026-03-10", "2026-03-13");
            return expectError(() -> book(w, REG, 201, "2026-03-12", "2026-03-14"),
                    "RoomNotAvailableException");
        });

        c.put("L2", () -> {
            Wiring w = sys("2026-03-01");
            book(w, REG, 201, "2026-03-10", "2026-03-13");
            book(w, REG, 201, "2026-03-13", "2026-03-15");
            return new Outcome("Accepted", true);
        });

        c.put("L3", () -> expectError(
                () -> book(sys("2026-03-01"), REG, 302, "2026-03-10", "2026-03-12"),
                "RoomNotAvailableException"));

        c.put("L4", () -> {
            Wiring w = sys("2026-03-10");
            Booking b = book(w, REG, 101, "2026-03-10", "2026-03-13");
            return expectError(() -> w.bookingService.checkIn(b.id()),
                    "InvalidStateTransitionException");
        });

        c.put("L5", () -> {
            Wiring w = sys("2026-03-10");
            Booking b = fullFlow(w);
            RoomStatus room = b.room().status();
            int tasks = w.housekeeping.listTasks().size();
            int audit = w.audit.entries().size();
            return new Outcome(
                    b.status() + ", " + room + ", " + tasks + " task, "
                            + audit + " audit lines",
                    b.status() == BookingStatus.CHECKED_OUT
                            && room == RoomStatus.DIRTY && tasks == 1 && audit >= 4);
        });

        c.put("L6", () -> {
            Wiring w = sys("2026-03-10");
            Booking b = fullFlow(w);
            HousekeepingTask task = w.housekeeping.listTasks().get(0);
            w.housekeeping.markClean(task.id());
            boolean completed = w.housekeeping.listTasks().get(0).completed();
            return new Outcome(b.room().status() + ", completed=" + completed,
                    b.room().status() == RoomStatus.AVAILABLE && completed);
        });

        c.put("L7", () -> {
            ByteArrayOutputStream log = new ByteArrayOutputStream();
            Wiring w = sys("2026-03-01", new PrintStream(log));
            Booking b = book(w, REG, 101, "2026-03-10", "2026-03-13");
            w.bookingService.pay(b.id());
            String text = log.toString().toUpperCase();
            boolean email = text.contains("EMAIL");
            boolean sms = text.contains("SMS");
            return new Outcome("email=" + email + ", sms=" + sms, email && !sms);
        });

        c.put("L8", () -> expectError(() -> new Email("ahmad.mail.com"),
                "ValidationException"));

        // ---------- Undo / Redo ----------
        c.put("U1", () -> {
            Wiring w = sys("2026-03-10");
            Booking b = fullFlow(w);
            w.history.undo();
            int tasks = w.housekeeping.listTasks().size();
            return new Outcome(
                    b.status() + ", " + b.room().status() + ", " + tasks + " tasks",
                    b.status() == BookingStatus.CHECKED_IN
                            && b.room().status() == RoomStatus.OCCUPIED && tasks == 0);
        });

        c.put("U2", () -> {
            Wiring w = sys("2026-03-10");
            Booking b = fullFlow(w);
            w.history.undo();
            w.history.redo();
            int tasks = w.housekeeping.listTasks().size();
            return new Outcome(
                    b.status() + ", " + b.room().status() + ", " + tasks + " task",
                    b.status() == BookingStatus.CHECKED_OUT
                            && b.room().status() == RoomStatus.DIRTY && tasks == 1);
        });

        c.put("U3", () -> {
            Wiring w = sys("2026-03-01");
            Booking b = book(w, REG, 101, "2026-03-10", "2026-03-13");
            w.bookingService.pay(b.id());
            w.history.execute(new CancelBookingCommand(w.bookingService, b.id()));
            try {
                w.history.undo();
                return new Outcome("undo was allowed", false);
            } catch (InvalidStateTransitionException e) {
                return new Outcome("Refused: " + e.getMessage(),
                        b.status() == BookingStatus.CANCELLED);
            }
        });

        return c;
    }

    // ---------- helpers for the checks ----------

    private static Wiring sys(String today) {
        return sys(today, new PrintStream(OutputStream.nullOutputStream()));
    }

    // A fresh system whose clock is fixed on "today".
    private static Wiring sys(String today, PrintStream out) {
        RoomRepository rooms = new InMemoryRoomRepository();
        rooms.save(new SingleRoomCreator().create(101, RoomStatus.AVAILABLE));
        rooms.save(new DoubleRoomCreator().create(201, RoomStatus.AVAILABLE));
        rooms.save(new SuiteRoomCreator().create(301, RoomStatus.AVAILABLE));
        rooms.save(new SuiteRoomCreator().create(302, RoomStatus.MAINTENANCE));

        Clock clock = Clock.fixed(
                LocalDate.parse(today).atStartOfDay(ZoneOffset.UTC).toInstant(),
                ZoneOffset.UTC
        );
        return new Wiring(rooms, clock, out);
    }

    private static Booking book(
            Wiring w,
            MembershipLevel level,
            int room,
            String in,
            String out,
            ExtraKind... extras
    ) {
        Guest guest = new Guest(
                "Test Guest",
                new Email("guest@example.com"),
                Optional.empty(),
                level
        );
        BookingBuilder builder = w.bookingService.newBuilder()
                .guest(guest)
                .room(w.rooms.find(room).orElseThrow())
                .stay(new DateRange(LocalDate.parse(in), LocalDate.parse(out)));
        for (ExtraKind e : extras) {
            builder.extra(e);
        }

        CreateBookingCommand command =
                new CreateBookingCommand(w.bookingService, builder);
        w.history.execute(command);
        return w.bookings.find(command.bookingId()).orElseThrow();
    }

    // P3: GOLD, Suite, 8 nights from 1 July, airport pickup + late checkout
    private static Booking p3(Wiring w) {
        return book(w, MembershipLevel.GOLD, 301, "2026-07-01", "2026-07-09",
                ExtraKind.AIRPORT_PICKUP, ExtraKind.LATE_CHECKOUT);
    }

    // P1 is booked, paid and cancelled on "today"; returns the refund.
    private static String cancelP1On(String today) {
        Wiring w = sys(today);
        Booking b = book(w, MembershipLevel.REGULAR, 101,
                "2026-03-10", "2026-03-13");
        w.bookingService.pay(b.id());
        w.history.execute(new CancelBookingCommand(w.bookingService, b.id()));
        return refunded(b);
    }

    // book -> pay -> check in -> check out, on the check-in date
    private static Booking fullFlow(Wiring w) {
        Booking b = book(w, MembershipLevel.REGULAR, 101,
                "2026-03-10", "2026-03-13");
        w.bookingService.pay(b.id());
        w.history.execute(new CheckInCommand(w.bookingService, b.id()));
        w.history.execute(new CheckOutCommand(w.bookingService, b.id()));
        return b;
    }

    private static String refunded(Booking b) {
        return b.payment().map(p -> p.refunded().toString()).orElse("0.00");
    }

    private static Outcome is(String actual, String expected) {
        return new Outcome(actual, actual.equals(expected));
    }

    private static Outcome expectError(Runnable action, String expected) {
        try {
            action.run();
            return new Outcome("no error", false);
        } catch (RuntimeException e) {
            String actual = e.getClass().getSimpleName();
            return new Outcome(actual + ": " + e.getMessage(),
                    actual.equals(expected));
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