package iwish.server.features.wishlist.domain;

@FunctionalInterface
public interface FriendshipChecker {
    boolean areFriends(int userAId, int userBId);
}
