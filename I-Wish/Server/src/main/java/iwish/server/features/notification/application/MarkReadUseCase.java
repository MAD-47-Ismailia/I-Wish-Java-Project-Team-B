package iwish.server.features.notification.application;

import iwish.server.core.db.TransactionRunner;
import iwish.server.features.notification.domain.InvalidNotificationIdException;
import iwish.server.features.notification.domain.NotificationNotFoundException;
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
        int outcome = tx.inTransaction(() -> {
            if (repo.markRead(notificationId, userId)) {
                return 1;
            }
            return repo.existsForRecipient(notificationId, userId) ? 0 : -1;
        });
        if (outcome < 0) {
            throw new NotificationNotFoundException(notificationId);
        }
        return outcome == 1;
    }

    public int markAllRead(int userId) {
        return tx.inTransaction(() -> repo.markAllReadByRecipientId(userId));
    }
}
