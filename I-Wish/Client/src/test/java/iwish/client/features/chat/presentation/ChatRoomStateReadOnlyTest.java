package iwish.client.features.chat.presentation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import iwish.common.chat.ChatMessage;
import iwish.common.chat.ChatRoom;
import iwish.common.chat.ChatRoomType;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class ChatRoomStateReadOnlyTest {

    private static ChatRoomState stateInRoom(int roomId) {
        ChatRoomState state = new ChatRoomState();
        state.roomProperty().set(new ChatRoom(roomId, ChatRoomType.GIFT_SECRET, null, 3));
        state.addMessage(new ChatMessage(1, roomId, 2, "one", Instant.now(), false));
        return state;
    }

    @Test
    void readOnly_startsOff() {
        assertFalse(new ChatRoomState().readOnlyProperty().get());
    }

    @Test
    void markDeleted_withMatchingRoom_blanksTheMessage() {
        ChatRoomState state = stateInRoom(10);

        state.markDeleted(10, 1);

        assertTrue(state.getMessages().get(0).isDeleted());
        assertEquals("", state.getMessages().get(0).getBody());
    }

    @Test
    void markDeleted_forAnotherRoom_changesNothing() {
        ChatRoomState state = stateInRoom(10);

        state.markDeleted(11, 1);

        assertFalse(state.getMessages().get(0).isDeleted());
    }

    @Test
    void chatRoomDto_readOnlyFlagDefaultsToFalseAndCanBeSet() {
        assertFalse(new ChatRoom(1, ChatRoomType.DIRECT, 2, null).isReadOnly());
        assertTrue(new ChatRoom(1, ChatRoomType.GIFT_SECRET, null, 3, null, true).isReadOnly());
    }
}
