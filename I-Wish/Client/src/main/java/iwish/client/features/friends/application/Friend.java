package iwish.client.features.friends.application;

import java.util.Arrays;
import java.util.Objects;

public final class Friend {

    private final int userId;
    private final String displayName;
    private final String email;
    private final boolean online;
    private final byte[] avatar;

    public Friend(int userId, String displayName, String email, boolean online) {
        this(userId, displayName, email, online, null);
    }

    public Friend(int userId, String displayName, String email, boolean online, byte[] avatar) {
        this.userId = userId;
        this.displayName = Objects.requireNonNull(displayName, "displayName");
        this.email = Objects.requireNonNull(email, "email");
        this.online = online;
        this.avatar = avatar == null ? null : Arrays.copyOf(avatar, avatar.length);
    }

    public int userId() {
        return userId;
    }

    public String displayName() {
        return displayName;
    }

    public String email() {
        return email;
    }

    public boolean online() {
        return online;
    }

    public byte[] avatar() {
        return avatar == null ? null : Arrays.copyOf(avatar, avatar.length);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof Friend other)) {
            return false;
        }
        return userId == other.userId
                && online == other.online
                && Objects.equals(displayName, other.displayName)
                && Objects.equals(email, other.email)
                && Arrays.equals(avatar, other.avatar);
    }

    @Override
    public int hashCode() {
        int result = Objects.hash(userId, displayName, email, online);
        result = 31 * result + Arrays.hashCode(avatar);
        return result;
    }
}
