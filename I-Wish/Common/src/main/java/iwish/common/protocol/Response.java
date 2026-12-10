package iwish.common.protocol;

import java.io.Serializable;
import java.util.Objects;

/**
 * Server-to-client response envelope echoing the originating {@code requestId}.
 * A {@code null} {@code error} indicates success.
 */
public final class Response implements Message {

    private static final long serialVersionUID = 1L;

    private final MessageType type;
    private final String requestId;
    private final ErrorCode error;
    private final String message;
    private final Serializable payload;

    public Response(MessageType type,
                    String requestId,
                    ErrorCode error,
                    String message,
                    Serializable payload) {
        if (error == null) {
            Objects.requireNonNull(type, "type");
            Objects.requireNonNull(requestId, "requestId");
        }
        this.type = type;
        this.requestId = requestId;
        this.error = error;
        this.message = message;
        this.payload = payload;
    }

    /**
     * Creates a successful response with a payload.
     */
    public static Response ok(MessageType type, String requestId, Serializable payload) {
        return new Response(
                Objects.requireNonNull(type, "type"),
                Objects.requireNonNull(requestId, "requestId"),
                null,
                null,
                payload);
    }

    /**
     * Creates a successful response without a payload.
     */
    public static Response ok(MessageType type, String requestId) {
        return ok(type, requestId, null);
    }

    /**
     * Creates an error response echoing {@code requestId}.
     */
    public static Response error(MessageType type, String requestId, ErrorCode error, String message) {
        return new Response(
                type,
                requestId,
                Objects.requireNonNull(error, "error"),
                message,
                null);
    }

    @Override
    public MessageType getType() {
        return type;
    }

    public String getRequestId() {
        return requestId;
    }

    public ErrorCode getError() {
        return error;
    }

    public String getMessage() {
        return message;
    }

    public Serializable getPayload() {
        return payload;
    }

    /**
     * Returns {@code true} when this response represents a successful result.
     */
    public boolean isSuccess() {
        return error == null;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof Response other)) {
            return false;
        }
        return type == other.type
                && Objects.equals(requestId, other.requestId)
                && error == other.error
                && Objects.equals(message, other.message)
                && Objects.equals(payload, other.payload);
    }

    @Override
    public int hashCode() {
        return Objects.hash(type, requestId, error, message, payload);
    }

    @Override
    public String toString() {
        return "Response[type=" + type
                + ", requestId=" + requestId
                + ", error=" + error
                + ", message=" + message
                + ", payload=" + payload + "]";
    }
}
