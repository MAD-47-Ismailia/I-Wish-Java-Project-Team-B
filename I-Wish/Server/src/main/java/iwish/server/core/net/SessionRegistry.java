package iwish.server.core.net;

import iwish.common.protocol.Event;
import iwish.common.protocol.MessageType;
import java.io.Serializable;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;


public final class SessionRegistry {

    private final ConcurrentHashMap<Integer, ClientHandler> sessions = new ConcurrentHashMap<>();

   
    public void register(int userId, ClientHandler handler) {
        Objects.requireNonNull(handler, "handler");
        ClientHandler previous = sessions.put(userId, handler);
        if (previous != null && previous != handler) {
            previous.sendQuietly(Event.of(MessageType.EVENT_SESSION_REPLACED));
            previous.closeFromRegistry();
        }
    }

   
    public boolean remove(int userId, ClientHandler handler) {
        if (handler == null) {
            return false;
        }
        return sessions.remove(userId, handler);
    }

 
    public void remove(int userId) {
        sessions.remove(userId);
    }

  
    public boolean isOnline(int userId) {
        return sessions.containsKey(userId);
    }

    /**
     * Pushes an event to {@code userId} if that user is currently online.
     */
    public boolean pushTo(int userId, Event event) {
        Objects.requireNonNull(event, "event");
        ClientHandler handler = sessions.get(userId);
        if (handler == null) {
            return false;
        }
        return handler.sendQuietly(event);
    }

   
    public boolean pushTo(int userId, MessageType type, Serializable payload) {
        return pushTo(userId, Event.of(type, payload));
    }

    public int activeCount() {
        return sessions.size();
    }

   
    public void clear() {
        sessions.clear();
    }
}
