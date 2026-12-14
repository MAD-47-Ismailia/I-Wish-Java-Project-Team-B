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
        assertTrue(NotificationActions.hasAction(null));
    }
}
