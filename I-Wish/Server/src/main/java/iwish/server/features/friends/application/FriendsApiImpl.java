package iwish.server.features.friends.application;

import iwish.server.features.friends.api.FriendsApi;
import iwish.server.features.friends.domain.Friendship;
import iwish.server.features.friends.domain.FriendshipRepository;
import iwish.server.features.friends.domain.UserPair;
import java.util.Objects;

public final class FriendsApiImpl implements FriendsApi {
    private final FriendshipRepository friendships;

    public FriendsApiImpl(FriendshipRepository friendships) {
        this.friendships = Objects.requireNonNull(friendships, "friendships");
    }

    @Override
    public boolean areFriends(int userId, int otherUserId) {
        if (userId == otherUserId) {
            return false;
        }
        return friendships.findByPair(UserPair.of(userId, otherUserId))
                .map(Friendship::isAccepted)
                .orElse(false);
    }
}
