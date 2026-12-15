package iwish.server.features.friends.domain;

public enum FriendshipStatus {
    PENDING,
    ACCEPTED,
    DECLINED,
    REMOVED;

    public boolean isClosed() {
        return this == DECLINED || this == REMOVED;
    }
}
