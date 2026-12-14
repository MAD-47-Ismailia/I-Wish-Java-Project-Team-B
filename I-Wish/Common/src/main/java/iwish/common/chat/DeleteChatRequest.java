package iwish.common.chat;

import java.io.Serializable;

/**
 * Payload of CHAT_DELETE_CHAT. Clears the room's history for the requesting user only;
 * the other members still see their messages. The answer is Boolean.TRUE.
 */
public final class DeleteChatRequest implements Serializable {
    private static final long serialVersionUID = 1L;

    private final int roomId;

    public DeleteChatRequest(int roomId) {
        this.roomId = roomId;
    }

    public int getRoomId() { return roomId; }
}
