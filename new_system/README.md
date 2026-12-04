# HotelHub C3 Console Starter

This Java 17 console project provides the three role menus, forms for the planned operations, and the Appendix A results table. A menu option displays **awaiting service connection** until its action is registered. The acceptance table shows **NOT RUN** for every scenario that still needs a real check.

## Run the console

Run this command from the project folder on macOS or Linux.

```sh
sh run.sh
```

Use JDK 17 or newer. The script uses `JAVA_HOME` when set, then tries the macOS JDK selector, then the Java tools on `PATH`. The source layout is `src/main/java` with resources in `src/main/resources`. The main class is `application.Main`.

Select **4. Run acceptance scenarios** on the main menu to see the expected results. Enter **0** inside a role menu to go back, then **0** on the main menu to exit.

## Connect the project services

`Main.java` supplies two maps. Put the service calls in `actions` and the Appendix A checks in `checks`. `ConsoleUI` reads text from the menus and calls the selected handler. Convert text to the application's types at the handler boundary and let the domain and services enforce their rules.

| Role | Action key | Input keys provided by the UI | Planned service call |
|---|---|---|---|
| Receptionist | `rooms.list` | None | `RoomRepository.all()` |
| Receptionist | `booking.create` | `name`, `email`, `phone`, `membership`, `roomNumber`, `checkIn`, `checkOut`, `extras`, `requests` | Fill `BookingBuilder` and execute `CreateBookingCommand` through `CommandHistory` |
| Receptionist | `booking.view` | `bookingId` | `BookingRepository.find(id)` and format its current status and total |
| Receptionist | `booking.pay` | `bookingId` | `BookingService.pay(id)` |
| Receptionist | `booking.checkIn` | `bookingId` | Execute `CheckInCommand` through `CommandHistory` |
| Receptionist | `booking.checkOut` | `bookingId` | Execute `CheckOutCommand` through `CommandHistory` |
| Receptionist | `booking.cancel` | `bookingId` | Execute `CancelBookingCommand` through `CommandHistory` |
| Receptionist | `booking.noShow` | `bookingId` | `BookingService.markNoShow(id)` |
| Receptionist | `history.undo` | None | `CommandHistory.undo()` |
| Receptionist | `history.redo` | None | `CommandHistory.redo()` |
| Housekeeping | `tasks.list` | None | `HousekeepingService.listTasks()` |
| Housekeeping | `tasks.clean` | `taskId` | `HousekeepingService.markClean(id)` |
| Manager | `pricing.switch` | `policy` | Resolve `STANDARD` or `RAMADAN` in the policy map and call `PricingService.usePolicy(...)` |
| Manager | `payment.switch` | `provider` | Resolve `PAYFAST` or `GLOBALPAY` in the provider map and call `BookingService.useGateway(...)` |
| Manager | `report.monthly` | `month`, `file` | Parse `YearMonth`, generate the report and publish it to the console and text file |

An action returns the text to display. Services can throw their custom exceptions and the menu will display the message and continue. The form passes optional blank input as an empty string. For example, use a default report filename when `file` is blank and convert a blank phone to `Optional.empty()` when building the guest.

Once `bookingService` exists, register this entry in the `actions` map in `Main.java`.

```java
Map.entry("booking.pay", fields -> {
    UUID bookingId = UUID.fromString(fields.get("bookingId"));
    bookingService.pay(bookingId);
    return "Payment recorded.";
})
```

Use `Map.ofEntries(...)` to put the action entries together. Payment reads the frozen booking total through the service. The UI asks only for the booking ID.

## Connect Appendix A checks

Register a `Supplier<AcceptanceScenarios.Outcome>` under each ID in `checks`. In each check, set up the scenario, call the real service or command, read the actual result, and return the comparison. `AcceptanceScenarios` displays the expected and actual values in adjacent columns and counts `PASS`, `FAIL`, and `NOT RUN` separately.

The P1 check reads the total from a fixture and compares it to `174.00`.

```java
Map.entry("P1", () -> {
    BigDecimal actual = runP1Fixture();
    boolean passed = new BigDecimal("174.00").equals(actual);
    return new AcceptanceScenarios.Outcome(actual.toPlainString(), passed);
})
```

Build each fixture with its own in-memory repositories and an injected fixed clock. Reproduce prerequisite steps inside the check. In Y3, attempt both providers on the same booking. In U1 and U2, check out with cleaning still pending. For expected failures, catch the intended custom exception and check the resulting state and message. The table treats an unexpected exception as a failure and continues with the next scenario.

| ID | Setup from Appendix A |
|---|---|
| P1 | REGULAR, Single, 3 nights, check-in 10 March, no extras, Standard |
| P2 | SILVER, Double, 2 nights, check-in 5 November, extra bed, Standard |
| P3 | GOLD, Suite, 8 nights, check-in 1 July, airport pickup and late checkout, Standard |
| P4 | REGULAR, Double, 3 nights, check-in 15 February, no extras, Ramadan Offer |
| P5 | Create P2 under Standard, change to Ramadan Offer, read the saved total again |
| Y1 | Pay the P1 booking through PayFast |
| Y2 | REGULAR, Suite, 20 nights, check-in 1 November, total 3784.50, pay through GlobalPay |
| Y3 | Reproduce the Y2 decline, change to PayFast, retry the same booking |
| R1 | Pay P1, then cancel on 1 March, nine days before arrival |
| R2 | Pay P1, then cancel on 6 March, four days before arrival |
| R3 | Pay P1, then cancel on 9 March, one day before arrival |
| R4 | Pay P3, then cancel one day before arrival with GOLD membership |
| R5 | Cancel an unpaid PENDING booking |
| L1 | Hold room 201 for 10–13 March and request the same room for 12–14 March |
| L2 | Hold room 201 for 10–13 March and request the same room for 13–15 March |
| L3 | Attempt to book room 302 from `rooms.txt` while in MAINTENANCE |
| L4 | Attempt to check in a PENDING booking |
| L5 | Create, pay, check in on the arrival date and check out. Inspect the room, task, notifications and audit entries |
| L6 | Reproduce L5, then complete the task through housekeeping |
| L7 | Confirm a booking for a guest with a valid email and no phone |
| L8 | Construct a guest with `ahmad.mail.com` as the email |
| U1 | Reproduce L5 through the receptionist workflow, then undo checkout before cleaning |
| U2 | Reproduce U1, then redo checkout |
| U3 | Pay and cancel P1 on 1 March, verify the refund, then request undo |

## Use the supplied project resources

- `src/main/resources/rooms.txt` is the room configuration from the starter.
- `src/main/java/com/thirdparty` contains the supplied PayFast and GlobalPay SDK classes for the future adapters.
- Keep the business classes independent of the console. `Main` assembles the services and supplies their handlers to the UI.
- If this console structure remains in the final implementation, include `AcceptanceScenarios`, the retained helper types, and the actual `ConsoleUI` dependencies in the final class UML.
