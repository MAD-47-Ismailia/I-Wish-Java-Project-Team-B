package iwish.common.chat;

import java.io.Serializable;

public final class LeaveChatRequest implements Serializable {
    private static final long serialVersionUID = 1L;

    private final int roomId;
    private final boolean clearHistory;

    public LeaveChatRequest(int roomId, boolean clearHistory) {
        this.roomId = roomId;
        this.clearHistory = clearHistory;
    }

    public int getRoomId() { return roomId; }
    public boolean isClearHistory() { return clearHistory; }
}
