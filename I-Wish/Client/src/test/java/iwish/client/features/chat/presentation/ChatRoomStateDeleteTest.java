package iwish.client.features.chat.presentation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import iwish.common.chat.ChatMessage;
import iwish.common.chat.ChatRoom;
import iwish.common.chat.ChatRoomType;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class ChatRoomStateDeleteTest {

    private static ChatRoomState stateWithTwoMessages() {
        ChatRoomState state = new ChatRoomState();
        state.roomProperty().set(new ChatRoom(10, ChatRoomType.DIRECT, 2, null));
        state.addMessage(new ChatMessage(1, 10, 2, "one", Instant.now(), false));
        state.addMessage(new ChatMessage(2, 10, 3, "two", Instant.now(), false));
        return state;
    }

    @Test
    void markDeleted_blanksOnlyThatMessage() {
        ChatRoomState state = stateWithTwoMessages();

        state.markDeleted(1);

        assertTrue(state.getMessages().get(0).isDeleted());
        assertEquals("", state.getMessages().get(0).getBody());
        assertEquals(2, state.getMessages().get(0).getSenderId());
        assertFalse(state.getMessages().get(1).isDeleted());
        assertEquals("two", state.getMessages().get(1).getBody());
    }

    @Test
    void markDeleted_unknownId_changesNothing() {
        ChatRoomState state = stateWithTwoMessages();

        state.markDeleted(99);

        assertFalse(state.getMessages().get(0).isDeleted());
        assertFalse(state.getMessages().get(1).isDeleted());
    }

    @Test
    void clearMessages_emptiesListAndHidesLoadOlder() {
        ChatRoomState state = stateWithTwoMessages();
        state.hasOlderProperty().set(true);

        state.clearMessages();

        assertTrue(state.getMessages().isEmpty());
        assertFalse(state.hasOlderProperty().get());
    }
}
