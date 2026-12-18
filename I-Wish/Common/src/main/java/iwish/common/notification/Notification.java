package iwish.common.notification;

import java.io.Serializable;

public final class Notification implements Serializable {
    private static final long serialVersionUID = 2L;

    private final long notificationId;
    private final String type;
    private final String message;
    private final boolean read;
    private final Long relatedId;
    private final long createdAtMillis;

    public Notification(long notificationId, String type, String message, boolean read) {
        this(notificationId, type, message, read, null);
    }

    public Notification(long notificationId, String type, String message, boolean read, Long relatedId) {
        this(notificationId, type, message, read, relatedId, 0L);
    }

    public Notification(long notificationId, String type, String message, boolean read, Long relatedId,
                        long createdAtMillis) {
        this.notificationId = notificationId;
        this.type = type;
        this.message = message;
        this.read = read;
        this.relatedId = relatedId;
        this.createdAtMillis = createdAtMillis;
    }

    public long getNotificationId() { return notificationId; }
    public String getType() { return type; }
    public String getMessage() { return message; }
    public boolean isRead() { return read; }

    public Long getRelatedId() { return relatedId; }

    /** When the notification was created, in epoch millis; 0 when unknown (older servers). */
    public long getCreatedAtMillis() { return createdAtMillis; }
}
