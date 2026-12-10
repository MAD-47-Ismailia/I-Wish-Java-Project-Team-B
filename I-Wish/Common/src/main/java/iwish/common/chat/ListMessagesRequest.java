package iwish.common.chat;

import java.io.Serializable;

/**
 * Payload of CHAT_LIST_MESSAGES. beforeMessageId is null for the newest page.
 * The response payload is an ArrayList of ChatMessage, oldest first.
 */
public final class ListMessagesRequest implements Serializable {
    private static final long serialVersionUID = 1L;

    private final int roomId;
    private final Long beforeMessageId;

    public ListMessagesRequest(int roomId, Long beforeMessageId) {
        this.roomId = roomId;
        this.beforeMessageId = beforeMessageId;
    }

    public int getRoomId() { return roomId; }
    public Long getBeforeMessageId() { return beforeMessageId; }
}
