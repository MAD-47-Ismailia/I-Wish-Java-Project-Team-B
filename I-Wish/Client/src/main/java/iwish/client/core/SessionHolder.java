package iwish.client.core;

import iwish.common.auth.User;
import java.util.Optional;

public final class SessionHolder {

    private volatile User currentUser;

    public void setCurrentUser(User user) {
        this.currentUser = user;
    }

    public Optional<User> getCurrentUser() {
        return Optional.ofNullable(currentUser);
    }

    public boolean isLoggedIn() {
        return currentUser != null;
    }

    public void clear() {
        this.currentUser = null;
    }
}
