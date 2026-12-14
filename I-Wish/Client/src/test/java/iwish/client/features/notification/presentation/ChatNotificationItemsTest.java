package iwish.client.features.notification.presentation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import iwish.common.notification.Notification;
import java.util.List;
import org.junit.jupiter.api.Test;

class ChatNotificationItemsTest {

    @Test
    void of_buildsAnUnreadEntryWithNegativeIdAndRoomAsRelatedId() {
        Notification entry = ChatNotificationItems.of(7, 42, "Mariam", 3);

        assertTrue(ChatNotificationItems.isChat(entry));
        assertFalse(entry.isRead());
        assertEquals(-7L, entry.getNotificationId());
        assertEquals(7, ChatNotificationItems.friendIdOf(entry));
        assertEquals(Long.valueOf(42), entry.getRelatedId());
        assertEquals("3 new messages from Mariam", entry.getMessage());
    }

    @Test
    void of_oneMessage_usesSingularText_andMissingNameFallsBack() {
        assertEquals("New message from Mariam", ChatNotificationItems.of(7, 42, "Mariam", 1).getMessage());
        assertEquals("New message from a friend", ChatNotificationItems.of(7, 42, " ", 1).getMessage());
    }

    @Test
    void isChat_falseForSavedNotificationsAndNull() {
        assertFalse(ChatNotificationItems.isChat(new Notification(5, "GIFT_RECEIVED", "x", false)));
        assertFalse(ChatNotificationItems.isChat(null));
    }

    @Test
    void state_upsertKeepsOneEntryPerChatAndMovesItToTop() {
        NotificationsState state = new NotificationsState();
        state.setNotifications(List.of(new Notification(1, "FRIEND_REQUEST", "a", false)));

        state.upsertTop(ChatNotificationItems.of(7, 42, "Mariam", 1));
        state.upsertTop(ChatNotificationItems.of(8, 43, "Eslam", 1));
        state.upsertTop(ChatNotificationItems.of(7, 42, "Mariam", 2));

        assertEquals(3, state.getNotifications().size());
        assertEquals("2 new messages from Mariam", state.getNotifications().get(0).getMessage());
        assertEquals(2, state.chatItems().size());
        assertEquals(3, state.unreadCountProperty().get());
    }

    @Test
    void state_removeChatItemsKeepsSavedOnes_removeByIdDropsOneEntry() {
        NotificationsState state = new NotificationsState();
        state.setNotifications(List.of(new Notification(1, "FRIEND_REQUEST", "a", false)));
        state.upsertTop(ChatNotificationItems.of(7, 42, "Mariam", 1));
        state.upsertTop(ChatNotificationItems.of(8, 43, "Eslam", 1));

        state.removeById(ChatNotificationItems.idFor(7));
        assertEquals(1, state.chatItems().size());

        state.removeChatItems();
        assertTrue(state.chatItems().isEmpty());
        assertEquals(1, state.getNotifications().size());
    }
}
