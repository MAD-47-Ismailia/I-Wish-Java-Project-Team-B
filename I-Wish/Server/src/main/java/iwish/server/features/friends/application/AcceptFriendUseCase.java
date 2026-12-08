package iwish.server.features.friends.application;

import iwish.server.features.friends.domain.FriendsError;
import iwish.server.features.friends.domain.FriendsEventPublisher;
import iwish.server.features.friends.domain.Friendship;
import iwish.server.features.friends.domain.FriendshipRepository;
import java.util.Objects;

public final class AcceptFriendUseCase {
    private final FriendshipRepository friendships;
    private final FriendsEventPublisher events;

    public AcceptFriendUseCase(FriendshipRepository friendships, FriendsEventPublisher events) {
        this.friendships = Objects.requireNonNull(friendships, "friendships");
        this.events = Objects.requireNonNull(events, "events");
    }

    public void execute(int recipientId, int requesterId) {
        Friendship friendship = FriendshipLookup.require(
                friendships, recipientId, requesterId, FriendsError.REQUEST_NOT_FOUND);
        friendship.accept(recipientId);
        friendships.update(friendship);
        events.friendsChanged(recipientId);
        events.friendsChanged(requesterId);
    }
}
