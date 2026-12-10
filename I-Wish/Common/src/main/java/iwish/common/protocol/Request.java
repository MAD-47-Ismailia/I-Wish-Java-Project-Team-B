package iwish.common.protocol;

import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;


public final class Request implements Message {

    private static final long serialVersionUID = 1L;

    private final MessageType type;
    private final String requestId;
    private final Serializable payload;

    public Request(MessageType type, String requestId, Serializable payload) {
        this.type = Objects.requireNonNull(type, "type");
        this.requestId = Objects.requireNonNull(requestId, "requestId");
        this.payload = payload;
    }

 
    public static Request of(MessageType type, Serializable payload) {
        return new Request(
                Objects.requireNonNull(type, "type"),
                UUID.randomUUID().toString(),
                payload);
    }

   
    public static Request of(MessageType type) {
        return of(type, null);
    }

    @Override
    public MessageType getType() {
        return type;
    }

    public String getRequestId() {
        return requestId;
    }

    public Serializable getPayload() {
        return payload;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof Request other)) {
            return false;
        }
        return type == other.type
                && Objects.equals(requestId, other.requestId)
                && Objects.equals(payload, other.payload);
    }

    @Override
    public int hashCode() {
        return Objects.hash(type, requestId, payload);
    }

    @Override
    public String toString() {
        return "Request[type=" + type
                + ", requestId=" + requestId
                + ", payload=" + payload + "]";
    }
}
