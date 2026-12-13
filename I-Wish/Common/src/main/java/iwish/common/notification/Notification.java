package iwish.common.notification;

import java.io.Serializable;

public final class Notification implements Serializable {
    private static final long serialVersionUID = 2L;

    private final long notificationId;
    private final String type;
    private final String message;
    private final boolean read;
    private final Long relatedId;

    public Notification(long notificationId, String type, String message, boolean read) {
        this(notificationId, type, message, read, null);
    }

    public Notification(long notificationId, String type, String message, boolean read, Long relatedId) {
        this.notificationId = notificationId;
        this.type = type;
        this.message = message;
        this.read = read;
        this.relatedId = relatedId;
    }

    public long getNotificationId() { return notificationId; }
    public String getType() { return type; }
    public String getMessage() { return message; }
    public boolean isRead() { return read; }

    /**
     * The friendship id for friend notices and the gift completion id for gift notices.
     * Null when the notice has nothing to open (for example a refund).
     */
    public Long getRelatedId() { return relatedId; }
}
