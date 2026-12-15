package iwish.server.core.net;

import iwish.common.protocol.Event;
import iwish.common.protocol.MessageType;
import java.io.Serializable;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

public final class SessionRegistry {
    public interface PresenceListener {
        void onPresenceChanged(int userId, boolean online);
    }
    private final ConcurrentHashMap<Integer, ClientHandler> sessions = new ConcurrentHashMap<>();
    private volatile PresenceListener presenceListener;

    public void setPresenceListener(PresenceListener listener) {
        this.presenceListener = listener;
    }

    private void notifyPresence(int userId, boolean online) {
        PresenceListener listener = presenceListener;
        if (listener != null) {
            try {
                listener.onPresenceChanged(userId, online);
            } catch (RuntimeException ignored) {
            }
        }
    }

    public void register(int userId, ClientHandler handler) {
        Objects.requireNonNull(handler, "handler");
        ClientHandler previous = sessions.put(userId, handler);
        if (previous != null && previous != handler) {
            previous.sendQuietly(Event.of(MessageType.EVENT_SESSION_REPLACED));
            previous.closeFromRegistry();
        }
        if (previous == null) {
            notifyPresence(userId, true);
        }
    }

    public boolean remove(int userId, ClientHandler handler) {
        if (handler == null) {
            return false;
        }
        boolean removed = sessions.remove(userId, handler);
        if (removed) {
            notifyPresence(userId, false);
        }
        return removed;
    }

    public void remove(int userId) {
        if (sessions.remove(userId) != null) {
            notifyPresence(userId, false);
        }
    }

    public boolean isOnline(int userId) {
        return sessions.containsKey(userId);
    }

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