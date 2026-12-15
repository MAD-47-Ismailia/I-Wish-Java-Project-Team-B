package iwish.server.features.friends.domain;

import java.util.Objects;

public final class UserPair {
    private final int lowId;
    private final int highId;

    private UserPair(int lowId, int highId) {
        this.lowId = lowId;
        this.highId = highId;
    }

    public static UserPair of(int firstUserId, int secondUserId) {
        if (firstUserId == secondUserId) {
            throw new FriendsException(FriendsError.SELF_REQUEST);
        }
        return new UserPair(Math.min(firstUserId, secondUserId), Math.max(firstUserId, secondUserId));
    }

    public int lowId() {
        return lowId;
    }

    public int highId() {
        return highId;
    }

    public boolean contains(int userId) {
        return userId == lowId || userId == highId;
    }

    public int other(int userId) {
        if (!contains(userId)) {
            throw new IllegalArgumentException("User " + userId + " is not part of " + this);
        }
        return userId == lowId ? highId : lowId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof UserPair)) {
            return false;
        }
        UserPair that = (UserPair) o;
        return lowId == that.lowId && highId == that.highId;
    }

    @Override
    public int hashCode() {
        return Objects.hash(lowId, highId);
    }

    @Override
    public String toString() {
        return "UserPair(" + lowId + ", " + highId + ")";
    }
}
