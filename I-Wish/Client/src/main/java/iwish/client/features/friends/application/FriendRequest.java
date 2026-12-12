package iwish.client.features.friends.application;

public record FriendRequest(int requestId, int fromUserId, String displayName, String email) {
}
