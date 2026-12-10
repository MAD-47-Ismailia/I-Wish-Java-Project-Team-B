package iwish.server.features.notification.application;   

import iwish.server.features.notification.domain.NotificationRepository;
import iwish.server.features.notification.domain.NotificationRow;
import java.util.List;

public class ListNotificationsUseCase {
    private final NotificationRepository repo;

    public ListNotificationsUseCase(NotificationRepository repo) {
        this.repo = repo;
    }

    public List<NotificationRow> list(int userId) {
        return repo.findAllByRecipientId(userId);
    }

    public int countUnread(int userId) {
        int count = 0;
        for (NotificationRow row : repo.findAllByRecipientId(userId)) {
            if (!row.isRead()) count++;
        }
        return count;
    }
}