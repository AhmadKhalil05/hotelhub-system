package events;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class BookingEventBus {

    private final List<BookingListener> listeners = new ArrayList<>();

    public void subscribe(BookingListener listener) {
        Objects.requireNonNull(listener);

        if (!listeners.contains(listener)) {
            listeners.add(listener);
        }
    }

    public void unsubscribe(BookingListener listener) {
        listeners.remove(listener);
    }

    public void publish(BookingEvent event) {

        for (BookingListener listener : List.copyOf(listeners)) {
            listener.onEvent(event);
        }
    }
}