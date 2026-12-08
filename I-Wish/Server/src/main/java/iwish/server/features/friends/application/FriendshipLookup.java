package iwish.server.features.friends.application;

import iwish.server.features.friends.domain.FriendsError;
import iwish.server.features.friends.domain.FriendsException;
import iwish.server.features.friends.domain.Friendship;
import iwish.server.features.friends.domain.FriendshipRepository;
import iwish.server.features.friends.domain.UserPair;

final class FriendshipLookup {
    private FriendshipLookup() {
    }

    static Friendship require(FriendshipRepository friendships, int userId, int otherUserId, FriendsError ifMissing) {
        return friendships.findByPair(UserPair.of(userId, otherUserId))
                .orElseThrow(() -> new FriendsException(ifMissing));
    }
}
