package iwish.server.features.notification.application;

import iwish.common.notification.Notification;
import iwish.server.core.db.TransactionRunner;
import iwish.server.features.notification.api.NotificationApi;
import iwish.server.features.notification.domain.NotificationPublisher;
import iwish.server.features.notification.domain.NotificationRepository;
import iwish.server.features.notification.domain.NotificationType;
import java.math.BigDecimal;

public class NotificationApiImpl implements NotificationApi {
    private final TransactionRunner tx;
    private final NotificationRepository repo;
    private final NotificationPublisher publisher;

    public NotificationApiImpl(TransactionRunner tx, NotificationRepository repo) {
        this(tx, repo, null);
    }

    public NotificationApiImpl(TransactionRunner tx, NotificationRepository repo, NotificationPublisher publisher) {
        this.tx = tx;
        this.repo = repo;
        this.publisher = publisher;
    }

    @Override
    public void saveFriendRequest(int recipientId, int friendshipId, String senderName) {
        String message = senderName + " sent you a friend request";
        publish(recipientId, tx.inTransaction(() ->
                save(recipientId, NotificationType.FRIEND_REQUEST, friendshipId, null, message)));
    }

    @Override
    public void saveFriendAccepted(int recipientId, int friendshipId, String friendName) {
        String message = friendName + " accepted your friend request";
        publish(recipientId, tx.inTransaction(() ->
                save(recipientId, NotificationType.FRIEND_ACCEPTED, friendshipId, null, message)));
    }

    @Override
    public void saveGiftCompleted(int recipientId, int completionId, String itemName) {
        String message = "The gift \"" + itemName + "\" is fully funded";
        publish(recipientId, tx.inTransaction(() ->
                saveOnce(recipientId, completionId, NotificationType.GIFT_COMPLETED, message)));
    }

    @Override
    public void saveGiftReceived(int recipientId, int completionId, String itemName) {
        String message = "You received \"" + itemName + "\" 🎁";
        publish(recipientId, tx.inTransaction(() ->
                saveOnce(recipientId, completionId, NotificationType.GIFT_RECEIVED, message)));
    }

    @Override
    public void saveContributionRefunded(int recipientId, int completionId, String itemName) {
        String message = "Your contribution to \"" + itemName + "\" was refunded";
        publish(recipientId, tx.inTransaction(() ->
                save(recipientId, NotificationType.CONTRIBUTION_REFUNDED, null, null, message)));
    }

    @Override
    public void saveContributionAdded(int recipientId, String contributorName, String ownerName,
                                      String itemName, BigDecimal amount, BigDecimal remaining) {
        String message = contributorName + " chipped in EGP " + amount.toPlainString() + " for "
                + ownerName + "'s \"" + itemName + "\" · EGP " + remaining.toPlainString() + " left";
        publish(recipientId, tx.inTransaction(() ->
                save(recipientId, NotificationType.CONTRIBUTION_ADDED, null, null, message)));
    }

    private Notification save(int recipientId, NotificationType type,
                              Integer friendshipId, Integer completionId, String message) {
        long id = repo.insert(recipientId, type, friendshipId, completionId, message);
        Long relatedId = friendshipId != null ? Long.valueOf(friendshipId)
                : (completionId == null ? null : Long.valueOf(completionId));
        return new Notification(id, type.name(), message, false, relatedId, System.currentTimeMillis());
    }

    private Notification saveOnce(int recipientId, int completionId, NotificationType type, String message) {
        if (repo.existsByRecipientIdAndCompletionIdAndType(recipientId, completionId, type)) {
            return null;
        }
        return save(recipientId, type, null, completionId, message);
    }

    private void publish(int recipientId, Notification notification) {
        if (publisher != null && notification != null) {
            publisher.publish(recipientId, notification);
        }
    }
}
