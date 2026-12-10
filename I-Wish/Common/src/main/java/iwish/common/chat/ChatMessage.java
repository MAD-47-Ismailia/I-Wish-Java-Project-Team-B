package iwish.common.chat;

import java.io.Serializable;
import java.time.Instant;

/** One chat message, as the client sees it. */
public final class ChatMessage implements Serializable {
    private static final long serialVersionUID = 1L;

    private final long messageId;
    private final int roomId;
    private final int senderId;
    private final String body;
    private final Instant sentAt;
    private final boolean deleted;

    public ChatMessage(long messageId, int roomId, int senderId,
                       String body, Instant sentAt, boolean deleted) {
        this.messageId = messageId;
        this.roomId = roomId;
        this.senderId = senderId;
        this.body = body;
        this.sentAt = sentAt;
        this.deleted = deleted;
    }

    public long getMessageId() { return messageId; }
    public int getRoomId() { return roomId; }
    public int getSenderId() { return senderId; }
    public String getBody() { return body; }
    public Instant getSentAt() { return sentAt; }
    public boolean isDeleted() { return deleted; }
}
