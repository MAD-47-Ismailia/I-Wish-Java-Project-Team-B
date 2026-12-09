package iwish.server.features.friends.application;

import iwish.server.features.friends.domain.FriendsError;
import iwish.server.features.friends.domain.FriendsException;
import iwish.server.features.friends.domain.Friendship;
import iwish.server.features.friends.domain.FriendshipRepository;
import iwish.server.features.friends.domain.UserDirectory;
import iwish.server.features.friends.domain.UserPair;
import iwish.server.features.friends.domain.UserProfile;
import java.util.Collections;

final class FriendshipLookup {
    private FriendshipLookup() {
    }

    static Friendship require(FriendshipRepository friendships, int userId, int otherUserId, FriendsError ifMissing) {
        return friendships.findByPair(UserPair.of(userId, otherUserId))
                .orElseThrow(() -> new FriendsException(ifMissing));
    }

    static String displayName(UserDirectory users, int userId) {
        UserProfile profile = users.findProfiles(Collections.singletonList(userId)).get(userId);
        return profile == null ? "A user" : profile.fullName();
    }
}
