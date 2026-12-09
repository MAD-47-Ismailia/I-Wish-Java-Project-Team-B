package iwish.server.features.notification.application;   

import iwish.server.features.notification.domain.NotificationRepository;

public class MarkReadService {
    private final NotificationRepository repo;

    public MarkReadService(NotificationRepository repo) {
        this.repo = repo;
    }
    
    public boolean markRead(int userId, long notificationId) {
        if (notificationId <= 0) {
            throw new IllegalArgumentException("Invalid notification id");
        }
        return repo.markRead(notificationId, userId);
    }
    
    public int markAllRead(int userId) {
        return repo.markAllReadByRecipientId(userId);
    }
}