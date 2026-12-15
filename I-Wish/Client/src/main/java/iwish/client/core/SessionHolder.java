package iwish.client.core;

import iwish.common.auth.User;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

public final class SessionHolder {

    private volatile User currentUser;
    private final List<Consumer<User>> listeners = new CopyOnWriteArrayList<>();

    public void setCurrentUser(User user) {
        this.currentUser = user;
        notifyListeners(user);
    }

    public Optional<User> getCurrentUser() {
        return Optional.ofNullable(currentUser);
    }

    public boolean isLoggedIn() {
        return currentUser != null;
    }

    public void clear() {
        this.currentUser = null;
        notifyListeners(null);
    }

    public Runnable addListener(Consumer<User> listener) {
        Objects.requireNonNull(listener, "listener");
        listeners.add(listener);
        return () -> listeners.remove(listener);
    }

    private void notifyListeners(User user) {
        for (Consumer<User> listener : listeners) {
            try {
                listener.accept(user);
            } catch (RuntimeException ignored) {
            }
        }
    }
}
