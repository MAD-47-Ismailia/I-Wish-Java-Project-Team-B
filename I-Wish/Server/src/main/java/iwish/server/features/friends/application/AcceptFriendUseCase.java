package iwish.server.features.friends.application;

import iwish.server.features.friends.domain.FriendNotifier;
import iwish.server.features.friends.domain.FriendsError;
import iwish.server.features.friends.domain.FriendsEventPublisher;
import iwish.server.features.friends.domain.Friendship;
import iwish.server.features.friends.domain.FriendshipRepository;
import iwish.server.features.friends.domain.UserDirectory;
import java.util.Objects;

public final class AcceptFriendUseCase {
    private final FriendshipRepository friendships;
    private final UserDirectory users;
    private final FriendsEventPublisher events;
    private final FriendNotifier notifier;

    public AcceptFriendUseCase(FriendshipRepository friendships, UserDirectory users,
                               FriendsEventPublisher events, FriendNotifier notifier) {
        this.friendships = Objects.requireNonNull(friendships, "friendships");
        this.users = Objects.requireNonNull(users, "users");
        this.events = Objects.requireNonNull(events, "events");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
    }

    public void execute(int recipientId, int requesterId) {
        Friendship friendship = FriendshipLookup.require(
                friendships, recipientId, requesterId, FriendsError.REQUEST_NOT_FOUND);
        friendship.accept(recipientId);
        friendships.update(friendship);
        notifier.friendRequestAccepted(requesterId, friendship.id(), FriendshipLookup.displayName(users, recipientId));
        events.friendsChanged(recipientId);
        events.friendsChanged(requesterId);
    }
}
