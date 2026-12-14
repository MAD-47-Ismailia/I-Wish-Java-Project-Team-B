package iwish.common.chat;

import java.io.Serializable;

/**
 * Payload of CHAT_LEAVE_SECRET. The user leaves a secret gift chat and stops getting its messages.
 * With clearHistory the messages so far are also hidden from them if they join again later.
 * The answer is Boolean.TRUE.
 */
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
