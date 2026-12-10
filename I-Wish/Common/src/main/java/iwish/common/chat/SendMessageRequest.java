package iwish.common.chat;

import java.io.Serializable;

/**
 * Payload of CHAT_SEND_MESSAGE. The response payload is the saved ChatMessage.
 * Online room members also get EVENT_CHAT_MESSAGE_RECEIVED with the same ChatMessage.
 */
public final class SendMessageRequest implements Serializable {
    private static final long serialVersionUID = 1L;

    private final int roomId;
    private final String body;

    public SendMessageRequest(int roomId, String body) {
        this.roomId = roomId;
        this.body = body;
    }

    public int getRoomId() { return roomId; }
    public String getBody() { return body; }
}
