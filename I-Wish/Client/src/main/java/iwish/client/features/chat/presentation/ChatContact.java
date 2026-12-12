package iwish.client.features.chat.presentation;

import java.util.Arrays;
import java.util.Objects;

public final class ChatContact {

    private final int friendId;
    private final String displayName;
    private final boolean online;
    private final byte[] avatar;

    public ChatContact(int friendId, String displayName, boolean online) {
        this(friendId, displayName, online, null);
    }

    public ChatContact(int friendId, String displayName, boolean online, byte[] avatar) {
        this.friendId = friendId;
        this.displayName = Objects.requireNonNull(displayName, "displayName");
        this.online = online;
        this.avatar = avatar == null ? null : Arrays.copyOf(avatar, avatar.length);
    }

    public int friendId() {
        return friendId;
    }

    public String displayName() {
        return displayName;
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
        if (!(obj instanceof ChatContact other)) {
            return false;
        }
        return friendId == other.friendId
                && online == other.online
                && Objects.equals(displayName, other.displayName)
                && Arrays.equals(avatar, other.avatar);
    }

    @Override
    public int hashCode() {
        int result = Objects.hash(friendId, displayName, online);
        result = 31 * result + Arrays.hashCode(avatar);
        return result;
    }
}
