package iwish.server.features.friends.application;

import iwish.server.features.friends.domain.FriendsError;
import iwish.server.features.friends.domain.Friendship;
import iwish.server.features.friends.domain.FriendshipRepository;
import java.util.Objects;

public final class DeclineFriendUseCase {
    private final FriendshipRepository friendships;

    public DeclineFriendUseCase(FriendshipRepository friendships) {
        this.friendships = Objects.requireNonNull(friendships, "friendships");
    }

    public void execute(int recipientId, int requesterId) {
        Friendship friendship = FriendshipLookup.require(
                friendships, recipientId, requesterId, FriendsError.REQUEST_NOT_FOUND);
        friendship.decline(recipientId);
        friendships.update(friendship);
    }
}
