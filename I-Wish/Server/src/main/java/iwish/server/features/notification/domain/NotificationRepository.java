package iwish.server.features.notification.domain;

import java.util.List;

public interface NotificationRepository {
    long insert(int recipientId, NotificationType type,
                Integer friendshipId, Integer completionId, String message);
    List<NotificationRow> findAllByRecipientId(int recipientId);
    boolean markRead(long notificationId, int recipientId);
    boolean existsForRecipient(long notificationId, int recipientId);
    int markAllReadByRecipientId(int recipientId);
    boolean existsByRecipientIdAndCompletionIdAndType(int recipientId, int completionId, NotificationType type);
}