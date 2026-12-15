package iwish.server.features.friends.application;

import iwish.server.features.contribution.api.RefundApi;
import iwish.server.features.friends.domain.FriendsError;
import iwish.server.features.friends.domain.FriendsEventPublisher;
import iwish.server.features.friends.domain.Friendship;
import iwish.server.features.friends.domain.FriendshipRepository;
import java.util.Objects;

public final class RemoveFriendUseCase {
    private final FriendshipRepository friendships;
    private final FriendsEventPublisher events;
    private final RefundApi refunds;

    public RemoveFriendUseCase(FriendshipRepository friendships, FriendsEventPublisher events, RefundApi refunds) {
        this.friendships = Objects.requireNonNull(friendships, "friendships");
        this.events = Objects.requireNonNull(events, "events");
        this.refunds = Objects.requireNonNull(refunds, "refunds");
    }

    public void execute(int userId, int friendId) {
        Friendship friendship = FriendshipLookup.require(
                friendships, userId, friendId, FriendsError.NOT_FRIENDS);
        friendship.remove(userId);
        friendships.update(friendship);
        refunds.refundBetweenFriends(userId, friendId);
        events.friendsChanged(userId);
        events.friendsChanged(friendId);
    }
}
