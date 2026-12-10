package iwish.server.features.friends.api;

public interface FriendsApi {
    boolean areFriends(int userId, int otherUserId);
}
