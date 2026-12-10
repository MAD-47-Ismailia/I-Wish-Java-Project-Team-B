package iwish.server.features.friends.application;

import iwish.server.features.friends.domain.Friendship;
import iwish.server.features.friends.domain.FriendshipRepository;
import iwish.server.features.friends.domain.PresenceChecker;
import iwish.server.features.friends.domain.UserDirectory;
import iwish.server.features.friends.domain.UserProfile;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

public final class ListFriendsUseCase {
    private static final Comparator<FriendView> ONLINE_FIRST_THEN_NAME =
            Comparator.comparing(FriendView::online).reversed()
                    .thenComparing(view -> view.profile().fullName(), String.CASE_INSENSITIVE_ORDER);

    private final FriendshipRepository friendships;
    private final UserDirectory users;
    private final PresenceChecker presence;

    public ListFriendsUseCase(FriendshipRepository friendships, UserDirectory users, PresenceChecker presence) {
        this.friendships = Objects.requireNonNull(friendships, "friendships");
        this.users = Objects.requireNonNull(users, "users");
        this.presence = Objects.requireNonNull(presence, "presence");
    }

    public List<FriendView> execute(int userId) {
        List<Integer> friendIds = friendships.findAllAcceptedByUserId(userId).stream()
                .map(friendship -> friendship.otherUser(userId))
                .collect(Collectors.toList());
        Map<Integer, UserProfile> profiles = users.findProfiles(friendIds);
        List<FriendView> result = new ArrayList<>();
        for (Integer friendId : friendIds) {
            UserProfile profile = profiles.get(friendId);
            if (profile != null) {
                result.add(new FriendView(profile, presence.isOnline(friendId)));
            }
        }
        result.sort(ONLINE_FIRST_THEN_NAME);
        return result;
    }
}
