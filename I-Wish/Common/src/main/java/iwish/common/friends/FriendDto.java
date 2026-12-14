package iwish.common.friends;

import java.io.Serializable;

public record FriendDto(int userId, String fullName, String email, boolean online, byte[] avatar)
        implements Serializable {

    public FriendDto(int userId, String fullName, String email, boolean online) {
        this(userId, fullName, email, online, null);
    }

    public int getUserId() {
        return userId;
    }

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    public boolean isOnline() {
        return online;
    }

    public byte[] getAvatar() {
        return avatar;
    }
}