package iwish.client.features.friends.application;

public record FriendRequest(int requestId, int fromUserId, String displayName, String email, byte[] avatar) {

    public FriendRequest(int requestId, int fromUserId, String displayName, String email) {
        this(requestId, fromUserId, displayName, email, null);
    }
}
