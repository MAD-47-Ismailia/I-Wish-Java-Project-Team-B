package iwish.server.features.video.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import iwish.server.features.video.domain.UploadSession;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class InMemoryUploadSessionStoreTest {

    @Test
    void enforcesSingleOpenUploadPerUserAndItemAndEvictsPrevious() {
        MutableClock clock = new MutableClock(Instant.parse("2026-12-14T18:00:00Z"));
        List<String> evicted = new ArrayList<>();
        InMemoryUploadSessionStore store = new InMemoryUploadSessionStore(
                clock, Duration.ofMinutes(5), session -> evicted.add(session.getUploadId()));

        for (int i = 0; i < 22; i++) {
            store.putReplacingUserItem(new UploadSession("u-" + i, 1, 2, 1024, clock.instant()));
        }

        assertEquals(1, store.activeCount());
        assertEquals(21, evicted.size());
        assertTrue(store.find("u-0").isEmpty());
        assertTrue(store.find("u-21").isPresent());
        assertFalse(store.find("u-21").orElseThrow().isClosed());
    }

    @Test
    void keepsSeparateUsersAndItemsIsolated() {
        MutableClock clock = new MutableClock(Instant.parse("2026-12-14T18:00:00Z"));
        InMemoryUploadSessionStore store = new InMemoryUploadSessionStore(clock, Duration.ofMinutes(5));

        store.putReplacingUserItem(new UploadSession("u-user2-item1", 1, 2, 1024, clock.instant()));
        store.putReplacingUserItem(new UploadSession("u-user3-item1", 1, 3, 1024, clock.instant()));
        store.putReplacingUserItem(new UploadSession("u-user2-item9", 9, 2, 1024, clock.instant()));

        assertEquals(3, store.activeCount());
        assertTrue(store.find("u-user2-item1").isPresent());
        assertTrue(store.find("u-user3-item1").isPresent());
        assertTrue(store.find("u-user2-item9").isPresent());
    }

    @Test
    void expiresIdleSessionsWhileRefreshingTouchedSessions() {
        MutableClock clock = new MutableClock(Instant.parse("2026-12-14T18:00:00Z"));
        List<String> evicted = new ArrayList<>();
        InMemoryUploadSessionStore store = new InMemoryUploadSessionStore(
                clock, Duration.ofMinutes(5), session -> evicted.add(session.getUploadId()));

        UploadSession idle = new UploadSession("idle", 1, 2, 1024, clock.instant());
        UploadSession active = new UploadSession("active", 2, 2, 1024, clock.instant());
        store.putReplacingUserItem(idle);
        store.putReplacingUserItem(active);

        clock.advance(Duration.ofMinutes(3));
        assertTrue(store.find("active").isPresent());

        clock.advance(Duration.ofMinutes(2));
        List<UploadSession> expired = store.purgeExpired();
        assertEquals(List.of("idle"), expired.stream().map(UploadSession::getUploadId).toList());
        assertEquals(List.of("idle"), evicted);
        assertTrue(idle.isClosed());
        assertTrue(store.find("idle").isEmpty());
        assertTrue(store.find("active").isPresent());

        clock.advance(Duration.ofMinutes(5));
        assertTrue(store.find("active").isEmpty());
        assertEquals(0, store.activeCount());
        assertTrue(active.isClosed());
    }

    private static final class MutableClock extends Clock {
        private Instant current;

        private MutableClock(Instant initial) {
            this.current = initial;
        }

        private void advance(Duration duration) {
            this.current = this.current.plus(duration);
        }

        @Override
        public ZoneId getZone() {
            return ZoneId.of("UTC");
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return current;
        }
    }
}
