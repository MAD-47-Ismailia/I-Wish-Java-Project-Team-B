package iwish.server.features.notification.application;

import iwish.server.core.db.TransactionRunner;
import iwish.server.features.notification.api.NotificationApi;
import iwish.server.features.notification.domain.NotificationRepository;
import iwish.server.features.notification.domain.NotificationType;

/**
 * Other features call this from inside their own tx.inTransaction(...).
 * Because TransactionRunner joins the caller's transaction, the notification
 * is saved on the same connection and commits or rolls back with the caller.
 */
public class NotificationApiImpl implements NotificationApi {
    private final TransactionRunner tx;
    private final NotificationRepository repo;

    public NotificationApiImpl(TransactionRunner tx, NotificationRepository repo) {
        this.tx = tx;
        this.repo = repo;
    }

    @Override
    public void saveFriendRequest(int recipientId, int friendshipId, String senderName) {
        tx.inTransaction(() -> {
            repo.insert(recipientId, NotificationType.FRIEND_REQUEST, friendshipId, null,
                    senderName + " sent you a friend request");
        });
    }

    @Override
    public void saveFriendAccepted(int recipientId, int friendshipId, String friendName) {
        tx.inTransaction(() -> {
            repo.insert(recipientId, NotificationType.FRIEND_ACCEPTED, friendshipId, null,
                    friendName + " accepted your friend request");
        });
    }

    @Override
    public void saveGiftCompleted(int recipientId, int completionId, String itemName) {
        tx.inTransaction(() -> saveOnce(recipientId, completionId, NotificationType.GIFT_COMPLETED,
                "The gift \"" + itemName + "\" is fully funded"));
    }

    @Override
    public void saveGiftReceived(int recipientId, int completionId, String itemName) {
        tx.inTransaction(() -> saveOnce(recipientId, completionId, NotificationType.GIFT_RECEIVED,
                "You received \"" + itemName + "\" 🎁"));
    }

    /**
     * The schema (CK_NOTIF_REF) requires COMPLETION_ID to be NULL for
     * CONTRIBUTION_REFUNDED, so completionId is not stored and there is no dedupe.
     */
    @Override
    public void saveContributionRefunded(int recipientId, int completionId, String itemName) {
        tx.inTransaction(() -> {
            repo.insert(recipientId, NotificationType.CONTRIBUTION_REFUNDED, null, null,
                    "Your contribution to \"" + itemName + "\" was refunded");
        });
    }

    private void saveOnce(int recipientId, int completionId, NotificationType type, String message) {
        if (!repo.existsByRecipientIdAndCompletionIdAndType(recipientId, completionId, type)) {
            repo.insert(recipientId, type, null, completionId, message);
        }
    }
}
