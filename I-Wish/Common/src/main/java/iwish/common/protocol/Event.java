package iwish.common.protocol;

import java.io.Serializable;
import java.util.Objects;

public final class Event implements Message {

    private static final long serialVersionUID = 1L;

    private final MessageType type;
    private final Serializable payload;

    public Event(MessageType type, Serializable payload) {
        this.type = Objects.requireNonNull(type, "type");
        this.payload = payload;
    }

    public static Event of(MessageType type, Serializable payload) {
        return new Event(type, payload);
    }


    public static Event of(MessageType type) {
        return of(type, null);
    }

    @Override
    public MessageType getType() {
        return type;
    }

    public Serializable getPayload() {
        return payload;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof Event other)) {
            return false;
        }
        return type == other.type
                && Objects.equals(payload, other.payload);
    }

    @Override
    public int hashCode() {
        return Objects.hash(type, payload);
    }

    @Override
    public String toString() {
        return "Event[type=" + type + ", payload=" + payload + "]";
    }
}
