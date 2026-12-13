package iwish.server.features.chat.domain;

/** A direct room of one user, with how many messages from the other person are still unread. */
public final class RoomUnread {
    private final int roomId;
    private final int otherUserId;
    private final int unreadCount;

    public RoomUnread(int roomId, int otherUserId, int unreadCount) {
        this.roomId = roomId;
        this.otherUserId = otherUserId;
        this.unreadCount = unreadCount;
    }

    public int getRoomId() { return roomId; }
    public int getOtherUserId() { return otherUserId; }
    public int getUnreadCount() { return unreadCount; }
}
