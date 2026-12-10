
package commands;

import java.util.UUID;

public interface Command {

    void execute();

    void undo();

    String name();

    UUID bookingId();
}
