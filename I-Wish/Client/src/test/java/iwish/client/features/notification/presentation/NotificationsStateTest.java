package iwish.client.features.notification.presentation;

import static org.junit.jupiter.api.Assertions.*;

import iwish.common.notification.Notification;
import java.util.List;
import org.junit.jupiter.api.Test;

class NotificationsStateTest {

    private static NotificationsState stateWithTwoUnread() {
        NotificationsState state = new NotificationsState();
        state.setNotifications(List.of(
                new Notification(1, "GIFT_COMPLETED", "a", false),
                new Notification(2, "FRIEND_REQUEST", "b", false),
                new Notification(3, "FRIEND_ACCEPTED", "c", true)));
        return state;
    }

    @Test
    void setNotifications_countsUnread() {
        assertEquals(2, stateWithTwoUnread().unreadCountProperty().get());
    }

    @Test
    void markRead_oneItem_updatesItemAndCount() {
        NotificationsState state = stateWithTwoUnread();
        state.markRead(1);

        assertTrue(state.getNotifications().get(0).isRead());
        assertFalse(state.getNotifications().get(1).isRead());
        assertEquals(1, state.unreadCountProperty().get());
    }

    @Test
    void markRead_unknownId_changesNothing() {
        NotificationsState state = stateWithTwoUnread();
        state.markRead(99);
        assertEquals(2, state.unreadCountProperty().get());
    }

    @Test
    void markAllRead_setsCountToZeroAndKeepsOrder() {
        NotificationsState state = stateWithTwoUnread();
        state.markAllRead();

        assertEquals(0, state.unreadCountProperty().get());
        assertEquals(1, state.getNotifications().get(0).getNotificationId());
        assertEquals("a", state.getNotifications().get(0).getMessage());
    }

    @Test
    void unreadOnly_showsOnlyUnreadAndUpdatesAfterMarkRead() {
        NotificationsState state = stateWithTwoUnread();
        state.unreadOnlyProperty().set(true);
        assertEquals(2, state.getVisibleNotifications().size());

        state.markRead(1);
        assertEquals(1, state.getVisibleNotifications().size());

        state.unreadOnlyProperty().set(false);
        assertEquals(3, state.getVisibleNotifications().size());
    }

    @Test
    void markRead_keepsRelatedId() {
        NotificationsState state = new NotificationsState();
        state.setNotifications(List.of(new Notification(5, "GIFT_COMPLETED", "done", false, 42L)));

        state.markRead(5);

        assertTrue(state.getNotifications().get(0).isRead());
        assertEquals(Long.valueOf(42), state.getNotifications().get(0).getRelatedId());
    }

    @Test
    void addNotification_goesOnTopOnceAndCountsUnread() {
        NotificationsState state = new NotificationsState();
        state.setNotifications(List.of(new Notification(1, "FRIEND_REQUEST", "old", true)));

        assertTrue(state.addNotification(new Notification(2, "FRIEND_ACCEPTED", "new", false)));
        assertFalse(state.addNotification(new Notification(2, "FRIEND_ACCEPTED", "new", false)));
        assertFalse(state.addNotification(null));

        assertEquals(2, state.getNotifications().size());
        assertEquals(2, state.getNotifications().get(0).getNotificationId());
        assertEquals(1, state.unreadCountProperty().get());
    }
}
