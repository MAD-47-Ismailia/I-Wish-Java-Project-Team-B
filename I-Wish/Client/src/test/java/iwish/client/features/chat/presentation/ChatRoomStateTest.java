package iwish.client.features.chat.presentation;

import static org.junit.jupiter.api.Assertions.*;

import iwish.common.chat.ChatMessage;
import iwish.common.chat.ChatRoom;
import iwish.common.chat.ChatRoomType;
import java.time.Instant;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ChatRoomStateTest {

    private static ChatMessage message(long id, int roomId) {
        return new ChatMessage(id, roomId, 2, "hi", Instant.now(), false);
    }

    @Test
    void addMessage_sameRoom_isAddedOnce() {
        ChatRoomState state = new ChatRoomState();
        state.roomProperty().set(new ChatRoom(10, ChatRoomType.DIRECT, 2, null));

        assertTrue(state.addMessage(message(1, 10)));
        assertFalse(state.addMessage(message(1, 10)));
        assertEquals(1, state.getMessages().size());
    }

    @Test
    void addMessage_otherRoomOrNoRoom_isIgnored() {
        ChatRoomState state = new ChatRoomState();
        assertFalse(state.addMessage(message(1, 10)));

        state.roomProperty().set(new ChatRoom(10, ChatRoomType.GIFT_SECRET, null, 7));
        assertFalse(state.addMessage(message(2, 11)));
        assertFalse(state.addMessage(null));
        assertTrue(state.getMessages().isEmpty());
    }

    @Test
    void prependOlder_putsPageAboveAndSkipsDuplicatesAndOtherRooms() {
        ChatRoomState state = new ChatRoomState();
        state.roomProperty().set(new ChatRoom(10, ChatRoomType.DIRECT, 2, null));
        state.addMessage(message(5, 10));
        state.addMessage(message(6, 10));

        int added = state.prependOlder(Arrays.asList(message(3, 10), message(4, 10), message(5, 10), message(9, 11)));

        assertEquals(2, added);
        assertEquals(4, state.getMessages().size());
        assertEquals(3, state.getMessages().get(0).getMessageId());
        assertEquals(4, state.getMessages().get(1).getMessageId());
        assertEquals(5, state.getMessages().get(2).getMessageId());
        assertEquals(Long.valueOf(3), state.oldestMessageId());
    }

    @Test
    void prependOlder_noRoomOrEmpty_addsNothing() {
        ChatRoomState state = new ChatRoomState();
        assertEquals(0, state.prependOlder(Arrays.asList(message(1, 10))));
        assertNull(state.oldestMessageId());

        state.roomProperty().set(new ChatRoom(10, ChatRoomType.DIRECT, 2, null));
        assertEquals(0, state.prependOlder(null));
        assertNull(state.oldestMessageId());
    }

    @Test
    void memberNames_knownAndFallback() {
        ChatRoomState state = new ChatRoomState();
        Map<Integer, String> names = new HashMap<>();
        names.put(2, "Abdelrahman");
        names.put(3, "You");
        state.setMemberNames(names);

        assertTrue(state.knowsMember(2));
        assertFalse(state.knowsMember(5));
        assertEquals("Abdelrahman", state.nameOf(2));
        assertEquals("Friend", state.nameOf(5));
    }
}
