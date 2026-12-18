package iwish.server.features.notification.api;

import java.math.BigDecimal;

public interface NotificationApi {
    void saveFriendRequest(int recipientId, int friendshipId, String senderName);
    void saveFriendAccepted(int recipientId, int friendshipId, String friendName);
    void saveGiftCompleted(int recipientId, int completionId, String itemName);
    void saveGiftReceived(int recipientId, int completionId, String itemName);
    void saveContributionRefunded(int recipientId, int completionId, String itemName);

    /** Tells a contributor about money added to a gift: "You" or a friend's name, never the gift owner. */
    void saveContributionAdded(int recipientId, String contributorName, String ownerName,
                               String itemName, BigDecimal amount, BigDecimal remaining);
}