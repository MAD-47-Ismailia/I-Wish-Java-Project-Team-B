package iwish.common.chat;

import java.io.Serializable;

/** One direct chat as the chat list needs it: who it is with, what is unread, and if they are online. */
public final class ChatRoomSummary implements Serializable {
    private static final long serialVersionUID = 1L;

    private final int roomId;
    private final int otherUserId;
    private final int unreadCount;
    private final boolean online;

    public ChatRoomSummary(int roomId, int otherUserId, int unreadCount, boolean online) {
        this.roomId = roomId;
        this.otherUserId = otherUserId;
        this.unreadCount = unreadCount;
        this.online = online;
    }

    public int getRoomId() { return roomId; }
    public int getOtherUserId() { return otherUserId; }
    public int getUnreadCount() { return unreadCount; }
    public boolean isOnline() { return online; }
}
