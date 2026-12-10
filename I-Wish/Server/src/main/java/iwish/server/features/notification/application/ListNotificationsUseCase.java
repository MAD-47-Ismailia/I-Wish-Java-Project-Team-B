package iwish.server.features.notification.application;

import iwish.server.core.db.TransactionRunner;
import iwish.server.features.notification.domain.NotificationRepository;
import iwish.server.features.notification.domain.NotificationRow;
import java.util.List;
import java.util.function.Supplier;

public class ListNotificationsUseCase {
    private final TransactionRunner tx;
    private final NotificationRepository repo;

    public ListNotificationsUseCase(TransactionRunner tx, NotificationRepository repo) {
        this.tx = tx;
        this.repo = repo;
    }

    public List<NotificationRow> list(int userId) {
        return tx.inTransaction(new ListWork(userId));
    }

    public int countUnread(int userId) {
        int count = 0;
        for (NotificationRow row : list(userId)) {
            if (!row.isRead()) count++;
        }
        return count;
    }

    private class ListWork implements Supplier<List<NotificationRow>> {
        private final int userId;

        ListWork(int userId) {
            this.userId = userId;
        }

        @Override
        public List<NotificationRow> get() {
            return repo.findAllByRecipientId(userId);
        }
    }
}
