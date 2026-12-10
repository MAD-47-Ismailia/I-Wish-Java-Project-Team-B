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
        tx.inTransaction(new SaveWork(recipientId, NotificationType.FRIEND_REQUEST, friendshipId, null,
                senderName + " sent you a friend request", false));
    }

    @Override
    public void saveFriendAccepted(int recipientId, int friendshipId, String friendName) {
        tx.inTransaction(new SaveWork(recipientId, NotificationType.FRIEND_ACCEPTED, friendshipId, null,
                friendName + " accepted your friend request", false));
    }

    @Override
    public void saveGiftCompleted(int recipientId, int completionId, String itemName) {
        tx.inTransaction(new SaveWork(recipientId, NotificationType.GIFT_COMPLETED, null, completionId,
                "The gift \"" + itemName + "\" is fully funded", true));
    }

    @Override
    public void saveGiftReceived(int recipientId, int completionId, String itemName) {
        tx.inTransaction(new SaveWork(recipientId, NotificationType.GIFT_RECEIVED, null, completionId,
                "You received \"" + itemName + "\" 🎁", true));
    }

    /**
     * The schema (CK_NOTIF_REF) requires COMPLETION_ID to be NULL for
     * CONTRIBUTION_REFUNDED, so completionId is not stored and there is no dedupe.
     */
    @Override
    public void saveContributionRefunded(int recipientId, int completionId, String itemName) {
        tx.inTransaction(new SaveWork(recipientId, NotificationType.CONTRIBUTION_REFUNDED, null, null,
                "Your contribution to \"" + itemName + "\" was refunded", false));
    }

    /** Inserts one notification. When onlyOnce is true it skips if the same one already exists. */
    private class SaveWork implements Runnable {
        private final int recipientId;
        private final NotificationType type;
        private final Integer friendshipId;
        private final Integer completionId;
        private final String message;
        private final boolean onlyOnce;

        SaveWork(int recipientId, NotificationType type, Integer friendshipId,
                 Integer completionId, String message, boolean onlyOnce) {
            this.recipientId = recipientId;
            this.type = type;
            this.friendshipId = friendshipId;
            this.completionId = completionId;
            this.message = message;
            this.onlyOnce = onlyOnce;
        }

        @Override
        public void run() {
            if (onlyOnce && repo.existsByRecipientIdAndCompletionIdAndType(recipientId, completionId, type)) {
                return;
            }
            repo.insert(recipientId, type, friendshipId, completionId, message);
        }
    }
}
