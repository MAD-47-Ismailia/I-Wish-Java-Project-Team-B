package iwish.client.features.chat.presentation;

import static org.junit.jupiter.api.Assertions.*;

import iwish.common.chat.ChatMessage;
import iwish.common.chat.ChatRoom;
import iwish.common.chat.ChatRoomType;
import java.time.Instant;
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
}
