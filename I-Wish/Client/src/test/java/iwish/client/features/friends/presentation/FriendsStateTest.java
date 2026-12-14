package iwish.client.features.friends.presentation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import iwish.client.features.friends.application.Friend;
import java.util.List;
import org.junit.jupiter.api.Test;

class FriendsStateTest {

    private static FriendsState stateWith(Friend... friends) {
        FriendsState state = new FriendsState();
        state.setFriends(List.of(friends));
        return state;
    }

    @Test
    void setOnline_friendComesOnline_updatesFriendAndOnlineCount() {
        FriendsState state = stateWith(
                new Friend(1, "Ali", "ali@example.com", false),
                new Friend(2, "Sara", "sara@example.com", false));

        Friend updated = state.setOnline(2, true);

        assertNotNull(updated);
        assertEquals(2, updated.userId());
        assertTrue(updated.online());
        assertEquals("Sara", updated.displayName());
        assertEquals("sara@example.com", updated.email());
        assertEquals(1, state.onlineCount());
        assertFalse(state.getVisibleFriends().get(0).online());
        assertTrue(state.getVisibleFriends().get(1).online());
    }

    @Test
    void setOnline_friendGoesOffline_updatesOnlineCount() {
        FriendsState state = stateWith(new Friend(1, "Ali", "ali@example.com", true));

        Friend updated = state.setOnline(1, false);

        assertNotNull(updated);
        assertFalse(updated.online());
        assertEquals(0, state.onlineCount());
    }

    @Test
    void setOnline_sameStatus_changesNothing() {
        FriendsState state = stateWith(new Friend(1, "Ali", "ali@example.com", true));

        assertNull(state.setOnline(1, true));
        assertEquals(1, state.onlineCount());
    }

    @Test
    void setOnline_unknownFriend_changesNothing() {
        FriendsState state = stateWith(new Friend(1, "Ali", "ali@example.com", false));

        assertNull(state.setOnline(99, true));
        assertEquals(0, state.onlineCount());
    }

    @Test
    void setOnline_keepsAvatarAndSearchFilter() {
        byte[] avatar = {1, 2, 3};
        FriendsState state = stateWith(
                new Friend(1, "Ali", "ali@example.com", false, avatar),
                new Friend(2, "Sara", "sara@example.com", false));
        state.searchTextProperty().set("ali");

        Friend updated = state.setOnline(1, true);

        assertNotNull(updated);
        assertEquals(3, updated.avatar().length);
        assertEquals(1, state.getVisibleFriends().size());
        assertTrue(state.getVisibleFriends().get(0).online());
    }
}
