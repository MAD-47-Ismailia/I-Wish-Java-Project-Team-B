package iwish.common.chat;

import java.io.Serializable;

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
