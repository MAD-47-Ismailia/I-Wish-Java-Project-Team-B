package iwish.common.chat;

import java.io.Serializable;

/** Payload of EVENT_CHAT_MESSAGE_DELETED: one message of a room was deleted by its sender. */
public final class MessageDeletedEvent implements Serializable {
    private static final long serialVersionUID = 1L;

    private final int roomId;
    private final long messageId;

    public MessageDeletedEvent(int roomId, long messageId) {
        this.roomId = roomId;
        this.messageId = messageId;
    }

    public int getRoomId() { return roomId; }
    public long getMessageId() { return messageId; }
}
