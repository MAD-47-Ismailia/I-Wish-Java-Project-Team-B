package iwish.server.features.friends.application;

import iwish.server.features.friends.domain.UserProfile;
import java.time.Instant;
import java.util.Objects;

public final class FriendRequestView {
    private final int friendshipId;
    private final UserProfile requester;
    private final Instant sentAt;

    public FriendRequestView(int friendshipId, UserProfile requester, Instant sentAt) {
        this.friendshipId = friendshipId;
        this.requester = Objects.requireNonNull(requester, "requester");
        this.sentAt = sentAt;
    }

    public int friendshipId() {
        return friendshipId;
    }

    public UserProfile requester() {
        return requester;
    }

    public Instant sentAt() {
        return sentAt;
    }
}
