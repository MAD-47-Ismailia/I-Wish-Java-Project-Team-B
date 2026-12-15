package iwish.common.notification;

import java.io.Serializable;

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
