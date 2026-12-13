package iwish.client.features.chat.presentation;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class ChatListStateTest {

    @Test
    void addUnread_raisesOnlyThatFriendsCount() {
        ChatListState state = new ChatListState();
        state.setContacts(List.of(
                new ChatContact(1, "Ali", true, null, 0),
                new ChatContact(2, "Sara", false, null, 4)));

        assertTrue(state.addUnread(1));
        assertTrue(state.addUnread(1));

        assertEquals(2, state.getVisibleContacts().get(0).unreadCount());
        assertEquals(4, state.getVisibleContacts().get(1).unreadCount());
        assertEquals(6, state.totalUnread());
    }

    @Test
    void addUnread_unknownFriend_changesNothing() {
        ChatListState state = new ChatListState();
        state.setContacts(List.of(new ChatContact(1, "Ali", true)));

        assertFalse(state.addUnread(99));
        assertEquals(0, state.totalUnread());
    }

    @Test
    void withPresence_keepsIdentityAndChangesOnlineAndUnread() {
        ChatContact contact = new ChatContact(1, "Ali", false);
        ChatContact updated = contact.withPresence(true, 3);

        assertEquals(1, updated.friendId());
        assertEquals("Ali", updated.displayName());
        assertTrue(updated.online());
        assertEquals(3, updated.unreadCount());
        assertEquals(0, new ChatContact(1, "Ali", false, null, -5).unreadCount());
    }

    @Test
    void setOnline_changesOnlyThatFriendAndKeepsUnread() {
        ChatListState state = new ChatListState();
        state.setContacts(List.of(
                new ChatContact(1, "Ali", false, null, 2),
                new ChatContact(2, "Sara", false, null, 0)));

        assertTrue(state.setOnline(1, true));
        assertFalse(state.setOnline(99, true));

        assertTrue(state.getVisibleContacts().get(0).online());
        assertEquals(2, state.getVisibleContacts().get(0).unreadCount());
        assertFalse(state.getVisibleContacts().get(1).online());
        assertEquals(1, state.onlineCount());

        state.setOnline(1, false);
        assertEquals(0, state.onlineCount());
    }
}
