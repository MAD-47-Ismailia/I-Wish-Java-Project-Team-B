package iwish.client.features.notification.presentation;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class NotificationActionsTest {

    @Test
    void refundNotificationHasNoAction() {
        assertFalse(NotificationActions.hasAction("CONTRIBUTION_REFUNDED"));
    }

    @Test
    void otherNotificationsKeepTheirAction() {
        assertTrue(NotificationActions.hasAction("FRIEND_REQUEST"));
        assertTrue(NotificationActions.hasAction("GIFT_RECEIVED"));
        assertTrue(NotificationActions.hasAction("CONTRIBUTION_ADDED"));
    }

    @Test
    void unknownTypesGetNoDeadEndButton() {
        assertFalse(NotificationActions.hasAction(null));
        assertFalse(NotificationActions.hasAction("SOMETHING_NEW"));
    }

    @Test
    void timeAgoIsShortAndHuman() {
        long now = 10L * 24 * 3_600_000;
        org.junit.jupiter.api.Assertions.assertEquals("", NotificationActions.timeAgo(0, now));
        org.junit.jupiter.api.Assertions.assertEquals("just now", NotificationActions.timeAgo(now - 20_000, now));
        org.junit.jupiter.api.Assertions.assertEquals("5 min ago", NotificationActions.timeAgo(now - 300_000, now));
        org.junit.jupiter.api.Assertions.assertEquals("1 hour ago", NotificationActions.timeAgo(now - 3_600_000, now));
        org.junit.jupiter.api.Assertions.assertEquals("2 days ago", NotificationActions.timeAgo(now - 2 * 86_400_000L, now));
    }
}
