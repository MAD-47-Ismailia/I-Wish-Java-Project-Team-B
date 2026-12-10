package iwish.common.notification;

import java.io.Serializable;

/**
 * Payload of NOTIFICATION_MARK_READ.
 * all = true marks every notification read and ignores notificationId.
 * The response payload is an Integer: how many notifications changed.
 */
public final class MarkReadRequest implements Serializable {
    private static final long serialVersionUID = 1L;

    private final long notificationId;
    private final boolean all;

    public MarkReadRequest(long notificationId, boolean all) {
        this.notificationId = notificationId;
        this.all = all;
    }

    public long getNotificationId() { return notificationId; }
    public boolean isAll() { return all; }
}
