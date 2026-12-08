package iwish.server.features.friends.application;

import iwish.server.features.friends.domain.Friendship;
import iwish.server.features.friends.domain.FriendshipRepository;
import iwish.server.features.friends.domain.UserDirectory;
import iwish.server.features.friends.domain.UserProfile;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

public final class ListFriendRequestsUseCase {
    private final FriendshipRepository friendships;
    private final UserDirectory users;

    public ListFriendRequestsUseCase(FriendshipRepository friendships, UserDirectory users) {
        this.friendships = Objects.requireNonNull(friendships, "friendships");
        this.users = Objects.requireNonNull(users, "users");
    }

    public List<FriendRequestView> execute(int recipientId) {
        List<Friendship> pending = friendships.findPendingByRecipientId(recipientId);
        Map<Integer, UserProfile> profiles = users.findProfiles(
                pending.stream().map(Friendship::requesterId).collect(Collectors.toList()));
        List<FriendRequestView> result = new ArrayList<>();
        for (Friendship request : pending) {
            UserProfile requester = profiles.get(request.requesterId());
            if (requester != null) {
                result.add(new FriendRequestView(request.id(), requester, request.createdAt()));
            }
        }
        return result;
    }
}
