package iwish.server.features.friends.domain;

public interface FriendNotifier {
    void friendRequestSent(int recipientId, int friendshipId, String senderName);

    void friendRequestAccepted(int recipientId, int friendshipId, String friendName);
}
