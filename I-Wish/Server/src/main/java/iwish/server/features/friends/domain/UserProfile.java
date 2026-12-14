package iwish.server.features.friends.domain;

import java.util.Objects;

public final class UserProfile {
    private final int userId;
    private final String username;
    private final String fullName;
    private final String avatarUrl;
    private final String email;
    private final byte[] avatar;

    public UserProfile(int userId, String username, String fullName, String avatarUrl) {
        this(userId, username, fullName, avatarUrl, "", null);
    }

    public UserProfile(int userId, String username, String fullName, String avatarUrl, String email) {
        this(userId, username, fullName, avatarUrl, email, null);
    }

    public UserProfile(int userId, String username, String fullName, String avatarUrl, String email, byte[] avatar) {
        this.userId = userId;
        this.username = Objects.requireNonNull(username, "username");
        this.fullName = Objects.requireNonNull(fullName, "fullName");
        this.avatarUrl = avatarUrl;
        this.email = email == null ? "" : email;
        this.avatar = avatar == null || avatar.length == 0 ? null : avatar.clone();
    }

    public int userId() {
        return userId;
    }

    public String username() {
        return username;
    }

    public String fullName() {
        return fullName;
    }

    public String avatarUrl() {
        return avatarUrl;
    }

    public String email() {
        return email;
    }

    /** Profile picture bytes (PNG/JPG) or null when the user has none. */
    public byte[] avatar() {
        return avatar == null ? null : avatar.clone();
    }
}