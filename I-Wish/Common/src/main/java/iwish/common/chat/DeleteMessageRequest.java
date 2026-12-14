package iwish.common.chat;

import java.io.Serializable;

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
