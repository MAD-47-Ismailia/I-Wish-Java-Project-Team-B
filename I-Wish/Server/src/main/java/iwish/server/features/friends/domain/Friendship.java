package iwish.server.features.friends.domain;

import java.time.Instant;
import java.util.Objects;

public final class Friendship {
    private final Integer id;
    private final UserPair pair;
    private int requesterId;
    private FriendshipStatus status;
    private final Instant createdAt;

    private Friendship(Integer id, UserPair pair, int requesterId, FriendshipStatus status, Instant createdAt) {
        if (!pair.contains(requesterId)) {
            throw new IllegalArgumentException("Requester must be one of the pair");
        }
        this.id = id;
        this.pair = Objects.requireNonNull(pair, "pair");
        this.requesterId = requesterId;
        this.status = Objects.requireNonNull(status, "status");
        this.createdAt = createdAt;
    }

    public static Friendship request(int requesterId, int recipientId) {
        return new Friendship(null, UserPair.of(requesterId, recipientId), requesterId, FriendshipStatus.PENDING, null);
    }

    public static Friendship restore(int id, UserPair pair, int requesterId, FriendshipStatus status, Instant createdAt) {
        return new Friendship(id, pair, requesterId, status, createdAt);
    }

    public Friendship withId(int newId) {
        return new Friendship(newId, pair, requesterId, status, createdAt);
    }

    public void requestAgain(int newRequesterId) {
        ensureMember(newRequesterId);
        if (status == FriendshipStatus.ACCEPTED) {
            throw new FriendsException(FriendsError.ALREADY_FRIENDS);
        }
        if (status == FriendshipStatus.PENDING) {
            throw new FriendsException(FriendsError.REQUEST_ALREADY_PENDING);
        }
        if (status == FriendshipStatus.DECLINED && newRequesterId == requesterId) {
            throw new FriendsException(FriendsError.REQUEST_DECLINED);
        }
        this.requesterId = newRequesterId;
        this.status = FriendshipStatus.PENDING;
    }

    public void accept(int actingUserId) {
        ensurePendingFor(actingUserId);
        status = FriendshipStatus.ACCEPTED;
    }

    public void decline(int actingUserId) {
        ensurePendingFor(actingUserId);
        status = FriendshipStatus.DECLINED;
    }

    public void remove(int actingUserId) {
        ensureMember(actingUserId);
        if (status != FriendshipStatus.ACCEPTED) {
            throw new FriendsException(FriendsError.NOT_FRIENDS);
        }
        status = FriendshipStatus.REMOVED;
    }

    public boolean isPendingFrom(int userId) {
        return status == FriendshipStatus.PENDING && requesterId == userId;
    }

    public boolean isAccepted() {
        return status == FriendshipStatus.ACCEPTED;
    }

    public int recipientId() {
        return pair.other(requesterId);
    }

    public int otherUser(int userId) {
        return pair.other(userId);
    }

    private void ensurePendingFor(int actingUserId) {
        ensureMember(actingUserId);
        if (status != FriendshipStatus.PENDING) {
            throw new FriendsException(FriendsError.REQUEST_NOT_FOUND);
        }
        if (actingUserId != recipientId()) {
            throw new FriendsException(FriendsError.NOT_RECIPIENT);
        }
    }

    private void ensureMember(int userId) {
        if (!pair.contains(userId)) {
            throw new FriendsException(FriendsError.REQUEST_NOT_FOUND);
        }
    }

    public Integer id() {
        return id;
    }

    public UserPair pair() {
        return pair;
    }

    public int requesterId() {
        return requesterId;
    }

    public FriendshipStatus status() {
        return status;
    }

    public Instant createdAt() {
        return createdAt;
    }
}
