package iwish.common.notification;

import java.io.Serializable;

/** One notification, as the client sees it. type is a NotificationType name, such as FRIEND_REQUEST. */
public final class Notification implements Serializable {
    private static final long serialVersionUID = 1L;

    private final long notificationId;
    private final String type;
    private final String message;
    private final boolean read;

    public Notification(long notificationId, String type, String message, boolean read) {
        this.notificationId = notificationId;
        this.type = type;
        this.message = message;
        this.read = read;
    }

    public long getNotificationId() { return notificationId; }
    public String getType() { return type; }
    public String getMessage() { return message; }
    public boolean isRead() { return read; }
}
