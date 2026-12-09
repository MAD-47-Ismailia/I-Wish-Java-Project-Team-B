package iwish.server.features.notification.application;

import iwish.server.features.notification.domain.NotificationRepository;
import iwish.server.features.notification.domain.InvalidNotificationIdException;

public class MarkReadUseCase {
    private final NotificationRepository repo;

    public MarkReadUseCase(NotificationRepository repo) {
        this.repo = repo;
    }

    public boolean markRead(int userId, long notificationId) {
        if (notificationId <= 0) {
            throw new InvalidNotificationIdException(notificationId);
        }
        return repo.markRead(notificationId, userId);
    }

    public int markAllRead(int userId) {
        return repo.markAllReadByRecipientId(userId);
    }
}