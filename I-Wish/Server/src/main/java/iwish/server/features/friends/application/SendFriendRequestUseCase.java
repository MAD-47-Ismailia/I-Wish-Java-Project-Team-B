package iwish.server.features.friends.application;

import iwish.server.features.friends.domain.FriendNotifier;
import iwish.server.features.friends.domain.FriendsError;
import iwish.server.features.friends.domain.FriendsException;
import iwish.server.features.friends.domain.Friendship;
import iwish.server.features.friends.domain.FriendshipRepository;
import iwish.server.features.friends.domain.UserDirectory;
import iwish.server.features.friends.domain.UserPair;
import java.util.Objects;
import java.util.Optional;

public final class SendFriendRequestUseCase {
    private final FriendshipRepository friendships;
    private final UserDirectory users;
    private final FriendNotifier notifier;
    private final AcceptFriendUseCase accept;

    public SendFriendRequestUseCase(FriendshipRepository friendships, UserDirectory users,
                                    FriendNotifier notifier, AcceptFriendUseCase accept) {
        this.friendships = Objects.requireNonNull(friendships, "friendships");
        this.users = Objects.requireNonNull(users, "users");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.accept = Objects.requireNonNull(accept, "accept");
    }

    /** Returns true when the other person had already asked, so the two are now friends. */
    public boolean execute(int requesterId, int recipientId) {
        UserPair pair = UserPair.of(requesterId, recipientId);
        if (!users.isActiveUser(recipientId)) {
            throw new FriendsException(FriendsError.USER_NOT_FOUND);
        }
        Optional<Friendship> existing = friendships.findByPair(pair);
        if (existing.isPresent() && existing.get().isPendingFrom(recipientId)) {
            accept.execute(requesterId, recipientId);
            return true;
        }
        int friendshipId = save(existing, requesterId, recipientId);
        notifier.friendRequestSent(recipientId, friendshipId, FriendshipLookup.displayName(users, requesterId));
        return false;
    }

    private int save(Optional<Friendship> existing, int requesterId, int recipientId) {
        if (existing.isPresent()) {
            Friendship friendship = existing.get();
            friendship.requestAgain(requesterId);
            friendships.update(friendship);
            return friendship.id();
        }
        return friendships.insert(Friendship.request(requesterId, recipientId)).id();
    }
}
