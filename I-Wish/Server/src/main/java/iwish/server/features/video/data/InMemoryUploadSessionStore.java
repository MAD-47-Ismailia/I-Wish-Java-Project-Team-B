package iwish.server.features.video.data;

import iwish.server.features.video.domain.UploadSession;
import iwish.server.features.video.domain.UploadSessionStore;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;

public final class InMemoryUploadSessionStore implements UploadSessionStore {
    public static final Duration DEFAULT_IDLE_TIMEOUT = Duration.ofMinutes(5);

    private final Object lock = new Object();
    private final Map<String, UploadSession> sessionsById = new HashMap<>();
    private final Map<UserItemKey, String> uploadIdByUserItem = new HashMap<>();
    private final Clock clock;
    private final Duration idleTimeout;
    private final Consumer<UploadSession> onEvict;

    public InMemoryUploadSessionStore() {
        this(Clock.systemUTC(), DEFAULT_IDLE_TIMEOUT, session -> {});
    }

    public InMemoryUploadSessionStore(Clock clock, Duration idleTimeout) {
        this(clock, idleTimeout, session -> {});
    }

    public InMemoryUploadSessionStore(
            Clock clock,
            Duration idleTimeout,
            Consumer<UploadSession> onEvict) {
        this.clock = Objects.requireNonNull(clock, "clock");
        this.idleTimeout = Objects.requireNonNull(idleTimeout, "idleTimeout");
        if (idleTimeout.isZero() || idleTimeout.isNegative()) {
            throw new IllegalArgumentException("idleTimeout must be positive");
        }
        this.onEvict = Objects.requireNonNull(onEvict, "onEvict");
    }

    @Override
    public void put(UploadSession session) {
        putReplacingUserItem(session);
    }

    @Override
    public Optional<UploadSession> putReplacingUserItem(UploadSession session) {
        Objects.requireNonNull(session, "session");
        List<UploadSession> expired;
        UploadSession replaced = null;
        Instant now = clock.instant();
        synchronized (lock) {
            expired = purgeExpiredLocked(now);
            UserItemKey key = new UserItemKey(session.getUploaderId(), session.getWishItemId());
            String previousId = uploadIdByUserItem.put(key, session.getUploadId());
            if (previousId != null && !previousId.equals(session.getUploadId())) {
                replaced = sessionsById.remove(previousId);
            }
            session.touch(now);
            sessionsById.put(session.getUploadId(), session);
        }
        notifyEvicted(expired);
        if (replaced != null) {
            replaced.close();
            onEvict.accept(replaced);
        }
        return Optional.ofNullable(replaced);
    }

    @Override
    public Optional<UploadSession> find(String uploadId) {
        if (uploadId == null || uploadId.isBlank()) {
            return Optional.empty();
        }
        List<UploadSession> expired;
        UploadSession found;
        Instant now = clock.instant();
        synchronized (lock) {
            expired = purgeExpiredLocked(now);
            found = sessionsById.get(uploadId);
            if (found != null) {
                found.touch(now);
            }
        }
        notifyEvicted(expired);
        return Optional.ofNullable(found);
    }

    @Override
    public Optional<UploadSession> remove(String uploadId) {
        if (uploadId == null || uploadId.isBlank()) {
            return Optional.empty();
        }
        UploadSession removed;
        synchronized (lock) {
            removed = sessionsById.remove(uploadId);
            if (removed != null) {
                removed.close();
                UserItemKey key = new UserItemKey(removed.getUploaderId(), removed.getWishItemId());
                if (uploadId.equals(uploadIdByUserItem.get(key))) {
                    uploadIdByUserItem.remove(key);
                }
            }
        }
        return Optional.ofNullable(removed);
    }

    @Override
    public List<UploadSession> purgeExpired() {
        List<UploadSession> expired;
        Instant now = clock.instant();
        synchronized (lock) {
            expired = purgeExpiredLocked(now);
        }
        notifyEvicted(expired);
        return expired;
    }

    @Override
    public Instant currentInstant() {
        return clock.instant();
    }

    @Override
    public int activeCount() {
        List<UploadSession> expired;
        int count;
        Instant now = clock.instant();
        synchronized (lock) {
            expired = purgeExpiredLocked(now);
            count = sessionsById.size();
        }
        notifyEvicted(expired);
        return count;
    }

    private List<UploadSession> purgeExpiredLocked(Instant now) {
        List<UploadSession> expired = new ArrayList<>();
        Iterator<Map.Entry<String, UploadSession>> iterator = sessionsById.entrySet().iterator();
        while (iterator.hasNext()) {
            UploadSession session = iterator.next().getValue();
            if (isExpired(session, now)) {
                iterator.remove();
                UserItemKey key = new UserItemKey(session.getUploaderId(), session.getWishItemId());
                if (session.getUploadId().equals(uploadIdByUserItem.get(key))) {
                    uploadIdByUserItem.remove(key);
                }
                expired.add(session);
            }
        }
        return expired;
    }

    private boolean isExpired(UploadSession session, Instant now) {
        return !session.getLastActivityAt().plus(idleTimeout).isAfter(now);
    }

    private void notifyEvicted(List<UploadSession> evicted) {
        for (UploadSession session : evicted) {
            session.close();
            onEvict.accept(session);
        }
    }

    private record UserItemKey(int uploaderId, int wishItemId) {
    }
}
