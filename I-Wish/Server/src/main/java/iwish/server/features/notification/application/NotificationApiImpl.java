package iwish.server.features.notification.application;

import iwish.server.features.notification.api.NotificationApi;
import iwish.server.features.notification.domain.NotificationRepository;
import iwish.server.features.notification.domain.NotificationType;

public class NotificationApiImpl implements NotificationApi {
    private final NotificationRepository repo;

    public NotificationApiImpl(NotificationRepository repo) {
        this.repo = repo;
    }

    @Override
    public void saveFriendRequest(int recipientId, int friendshipId, String senderName) {
        repo.insert(recipientId, NotificationType.FRIEND_REQUEST, friendshipId, null,
                senderName + " sent you a friend request");
    }

    @Override
    public void saveFriendAccepted(int recipientId, int friendshipId, String friendName) {
        repo.insert(recipientId, NotificationType.FRIEND_ACCEPTED, friendshipId, null,
                friendName + " accepted your friend request");
    }

    @Override
    public void saveGiftCompleted(int recipientId, int completionId, String itemName) {
        saveOnce(recipientId, completionId, NotificationType.GIFT_COMPLETED,
                "The gift \"" + itemName + "\" is fully funded");
    }

    @Override
    public void saveGiftReceived(int recipientId, int completionId, String itemName) {
        saveOnce(recipientId, completionId, NotificationType.GIFT_RECEIVED,
                "You received \"" + itemName + "\" 🎁");
    }
    
    @Override
    public void saveContributionRefunded(int recipientId, int completionId, String itemName) {
        saveOnce(recipientId, completionId, NotificationType.CONTRIBUTION_REFUNDED,
                "Your contribution to \"" + itemName + "\" was refunded");
    }

    private void saveOnce(int recipientId, int completionId, NotificationType type, String msg) {
        if (!repo.existsByRecipientIdAndCompletionIdAndType(recipientId, completionId, type)) {
            repo.insert(recipientId, type, null, completionId, msg);
        }
    }
}