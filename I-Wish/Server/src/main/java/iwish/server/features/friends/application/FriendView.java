package iwish.server.features.friends.application;

import iwish.server.features.friends.domain.UserProfile;
import java.util.Objects;

public final class FriendView {
    private final UserProfile profile;
    private final boolean online;

    public FriendView(UserProfile profile, boolean online) {
        this.profile = Objects.requireNonNull(profile, "profile");
        this.online = online;
    }

    public UserProfile profile() {
        return profile;
    }

    public boolean online() {
        return online;
    }
}
