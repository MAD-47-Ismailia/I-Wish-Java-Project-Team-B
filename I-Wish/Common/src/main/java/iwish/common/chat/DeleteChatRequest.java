package iwish.common.chat;

import java.io.Serializable;

public final class DeleteChatRequest implements Serializable {
    private static final long serialVersionUID = 1L;

    private final int roomId;

    public DeleteChatRequest(int roomId) {
        this.roomId = roomId;
    }

    public int getRoomId() { return roomId; }
}
