package iwish.common.chat;

import java.io.Serializable;

/** Payload of CHAT_DELETE_MESSAGE. The answer is Boolean.TRUE. Only the sender can delete a message. */
public final class DeleteMessageRequest implements Serializable {
    private static final long serialVersionUID = 1L;

    private final int roomId;
    private final long messageId;

    public DeleteMessageRequest(int roomId, long messageId) {
        this.roomId = roomId;
        this.messageId = messageId;
    }

    public int getRoomId() { return roomId; }
    public long getMessageId() { return messageId; }
}
