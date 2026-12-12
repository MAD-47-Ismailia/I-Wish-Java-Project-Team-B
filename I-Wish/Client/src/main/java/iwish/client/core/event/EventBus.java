package iwish.client.core.event;

import iwish.common.protocol.Event;
import iwish.common.protocol.MessageType;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

public final class EventBus {

    private final Map<MessageType, List<Consumer<Event>>> typedListeners = new ConcurrentHashMap<>();
    private final List<Consumer<Event>> globalListeners = new CopyOnWriteArrayList<>();

    public Runnable subscribe(MessageType type, Consumer<Event> listener) {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(listener, "listener");
        List<Consumer<Event>> list = typedListeners.computeIfAbsent(type, k -> new CopyOnWriteArrayList<>());
        list.add(listener);
        return () -> list.remove(listener);
    }

    public Runnable subscribeAll(Consumer<Event> listener) {
        Objects.requireNonNull(listener, "listener");
        globalListeners.add(listener);
        return () -> globalListeners.remove(listener);
    }

    public void publish(Event event) {
        if (event == null || event.getType() == null) {
            return;
        }
        List<Consumer<Event>> list = typedListeners.get(event.getType());
        if (list != null) {
            for (Consumer<Event> listener : list) {
                notifySafely(listener, event);
            }
        }
        for (Consumer<Event> listener : globalListeners) {
            notifySafely(listener, event);
        }
    }

    private static void notifySafely(Consumer<Event> listener, Event event) {
        try {
            listener.accept(event);
        } catch (RuntimeException ignored) {
          
        }
    }
}
