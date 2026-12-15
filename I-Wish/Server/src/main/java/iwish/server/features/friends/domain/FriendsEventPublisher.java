package iwish.server.features.friends.domain;

@FunctionalInterface
public interface FriendsEventPublisher {
    void friendsChanged(int userId);
}
