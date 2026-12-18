package iwish.server.features.notification.domain;

public final class NotificationRow {
    private final long notificationId;
    private final int recipientId;
    private final NotificationType type;
    private final Integer friendshipId;
    private final Integer completionId;
    private final String message;
    private final boolean read;
    private final long createdAtMillis;

    public NotificationRow(long notificationId, int recipientId, NotificationType type,
                           Integer friendshipId, Integer completionId,
                           String message, boolean read) {
        this(notificationId, recipientId, type, friendshipId, completionId, message, read, 0L);
    }

    public NotificationRow(long notificationId, int recipientId, NotificationType type,
                           Integer friendshipId, Integer completionId,
                           String message, boolean read, long createdAtMillis) {
        this.notificationId = notificationId;
        this.recipientId = recipientId;
        this.type = type;
        this.friendshipId = friendshipId;
        this.completionId = completionId;
        this.message = message;
        this.read = read;
        this.createdAtMillis = createdAtMillis;
    }

    public long getNotificationId() { return notificationId; }
    public int getRecipientId() { return recipientId; }
    public NotificationType getType() { return type; }
    public Integer getFriendshipId() { return friendshipId; }
    public Integer getCompletionId() { return completionId; }
    public String getMessage() { return message; }
    public boolean isRead() { return read; }
    public long getCreatedAtMillis() { return createdAtMillis; }

    public Long getRelatedId() {
        if (friendshipId != null) {
            return friendshipId.longValue();
        }
        return completionId == null ? null : completionId.longValue();
    }
}
