package iwish.server.features.notification.application;

import iwish.server.core.db.TransactionRunner;
import iwish.server.features.notification.domain.InvalidNotificationIdException;
import iwish.server.features.notification.domain.NotificationRepository;
import java.util.function.Supplier;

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
        return tx.inTransaction(new MarkOneWork(userId, notificationId));
    }

    public int markAllRead(int userId) {
        return tx.inTransaction(new MarkAllWork(userId));
    }

    private class MarkOneWork implements Supplier<Boolean> {
        private final int userId;
        private final long notificationId;

        MarkOneWork(int userId, long notificationId) {
            this.userId = userId;
            this.notificationId = notificationId;
        }

        @Override
        public Boolean get() {
            return repo.markRead(notificationId, userId);
        }
    }

    private class MarkAllWork implements Supplier<Integer> {
        private final int userId;

        MarkAllWork(int userId) {
            this.userId = userId;
        }

        @Override
        public Integer get() {
            return repo.markAllReadByRecipientId(userId);
        }
    }
}
