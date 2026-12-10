package iwish.server.features.notification.application;

import iwish.server.core.db.TransactionRunner;
import iwish.server.features.notification.domain.InvalidNotificationIdException;
import iwish.server.features.notification.domain.NotificationRepository;

public class MarkReadUseCase {
    private final TransactionRunner tx;
    private final NotificationRepository repo;

    public MarkReadUseCase(TransactionRunner tx, NotificationRepository repo) {
        this.tx = tx;
        this.repo = repo;
    }

    public boolean markRead(int userId, long notificationId) {
        if (notificationId <= 0) {
            throw new InvalidNotificationIdException(notificationId);
        }
        return tx.inTransaction(() -> repo.markRead(notificationId, userId));
    }

    public int markAllRead(int userId) {
        return tx.inTransaction(() -> repo.markAllReadByRecipientId(userId));
    }
}
