package iwish.client.core.navigation;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Objects;
import java.util.Optional;

public final class NavigationHistory {

    public record Entry(Screen screen, Object args) {
        public Entry {
            Objects.requireNonNull(screen, "screen");
        }
    }

    private final Deque<Entry> backStack = new ArrayDeque<>();
    private Entry current;

    public Entry navigateTo(Screen screen, Object args) {
        Objects.requireNonNull(screen, "screen");
        if (current != null) {
            backStack.push(current);
        }
        current = new Entry(screen, args);
        return current;
    }

    public Entry resetTo(Screen screen, Object args) {
        Objects.requireNonNull(screen, "screen");
        backStack.clear();
        current = new Entry(screen, args);
        return current;
    }

    public Optional<Entry> back() {
        if (backStack.isEmpty()) {
            return Optional.empty();
        }
        current = backStack.pop();
        return Optional.of(current);
    }

    public boolean canGoBack() {
        return !backStack.isEmpty();
    }

    public int depth() {
        return backStack.size();
    }

    public void clear() {
        backStack.clear();
        current = null;
    }

    public Optional<Entry> getCurrent() {
        return Optional.ofNullable(current);
    }
}
