package iwish.server.features.notification.api;

public interface NotificationApi {
    void saveFriendRequest(int recipientId, int friendshipId, String senderName);
    void saveFriendAccepted(int recipientId, int friendshipId, String friendName);
    void saveGiftCompleted(int recipientId, int completionId, String itemName);
    void saveGiftReceived(int recipientId, int completionId, String itemName);
    void saveContributionRefunded(int recipientId, int completionId, String itemName);
}