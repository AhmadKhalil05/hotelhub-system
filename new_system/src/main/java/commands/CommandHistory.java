
package commands;

import events.AuditLog;

import java.time.Clock;
import java.util.ArrayDeque;
import java.util.Deque;

public class CommandHistory {

    private final Deque<Command> undoStack = new ArrayDeque<>();
    private final Deque<Command> redoStack = new ArrayDeque<>();

    private final AuditLog audit;
    private final Clock clock;

    public CommandHistory(AuditLog audit, Clock clock) {
        this.audit = audit;
        this.clock = clock;
    }

    public void execute(Command command) {
        command.execute();

        undoStack.push(command);
        redoStack.clear();

        audit.record(
                command.name(),
                command.bookingId(),
                clock.instant()
        );
    }

    public void undo() {
        if (undoStack.isEmpty()) {
            return;
        }

        Command command = undoStack.peek();

        // If undo fails, the command stays in undoStack.
        command.undo();

        undoStack.pop();
        redoStack.push(command);

        audit.record(
                "UNDO_" + command.name(),
                command.bookingId(),
                clock.instant()
        );
    }

    public void redo() {
        if (redoStack.isEmpty()) {
            return;
        }

        Command command = redoStack.peek();

        // If execution fails, the command stays in redoStack.
        command.execute();

        redoStack.pop();
        undoStack.push(command);

        audit.record(
                "REDO_" + command.name(),
                command.bookingId(),
                clock.instant()
        );
    }
}
