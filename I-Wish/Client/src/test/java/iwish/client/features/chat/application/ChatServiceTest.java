package iwish.client.features.chat.application;

import static org.junit.jupiter.api.Assertions.*;

import iwish.client.core.SessionHolder;
import iwish.client.core.network.ServerTransport;
import iwish.client.core.network.ServiceException;
import iwish.common.auth.User;
import iwish.common.chat.ChatMessage;
import iwish.common.chat.ChatRoom;
import iwish.common.chat.ChatRoomSummary;
import iwish.common.chat.ChatRoomType;
import iwish.common.chat.JoinSecretChatRequest;
import iwish.common.chat.ListMessagesRequest;
import iwish.common.chat.OpenDirectChatRequest;
import iwish.common.chat.SendMessageRequest;
import iwish.common.protocol.ErrorCode;
import iwish.common.protocol.MessageType;
import iwish.common.protocol.Request;
import iwish.common.protocol.Response;
import java.io.Serializable;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class ChatServiceTest {

    @Test
    void openDirectChat_friend_sendsFriendIdAndReturnsRoom() {
        FakeTransport transport = FakeTransport.answering(new ChatRoom(10, ChatRoomType.DIRECT, 7, null));
        ChatService service = new ChatService(transport, new SessionHolder());

        ChatRoom room = service.openDirectChat(7);

        assertEquals(MessageType.CHAT_OPEN_DIRECT, transport.lastRequest.getType());
        assertEquals(7, ((OpenDirectChatRequest) transport.lastRequest.getPayload()).getFriendId());
        assertEquals(10, room.getRoomId());
    }

    @Test
    void openDirectChat_notFriends_throwsFriendlyMessage() {
        FakeTransport transport = FakeTransport.failing(ErrorCode.NOT_FRIENDS);
        ChatService service = new ChatService(transport, new SessionHolder());

        ServiceException ex = null;
        try {
            service.openDirectChat(7);
            fail("Expected ServiceException");
        } catch (ServiceException thrown) {
            ex = thrown;
        }

        assertEquals(ErrorCode.NOT_FRIENDS, ex.getErrorCode());
        assertEquals(ChatService.MSG_NOT_FRIENDS, ex.getMessage());
    }

    @Test
    void listRoomSummaries_returnsUnreadAndOnlinePerRoom() {
        ArrayList<ChatRoomSummary> items = new ArrayList<>();
        items.add(new ChatRoomSummary(10, 7, 3, true));
        FakeTransport transport = FakeTransport.answering(items);
        ChatService service = new ChatService(transport, new SessionHolder());

        List<ChatRoomSummary> summaries = service.listRoomSummaries();

        assertEquals(MessageType.CHAT_LIST_ROOMS, transport.lastRequest.getType());
        assertEquals(1, summaries.size());
        assertEquals(7, summaries.get(0).getOtherUserId());
        assertEquals(3, summaries.get(0).getUnreadCount());
        assertTrue(summaries.get(0).isOnline());
    }

    @Test
    void markRoomRead_sendsRoomId_andNotFoundIsFriendly() {
        FakeTransport ok = FakeTransport.answering(Boolean.TRUE);
        new ChatService(ok, new SessionHolder()).markRoomRead(10);
        assertEquals(MessageType.CHAT_MARK_READ, ok.lastRequest.getType());
        assertEquals(Integer.valueOf(10), ok.lastRequest.getPayload());

        ServiceException ex = null;
        try {
            new ChatService(FakeTransport.failing(ErrorCode.NOT_FOUND), new SessionHolder()).markRoomRead(10);
            fail("Expected ServiceException");
        } catch (ServiceException thrown) {
            ex = thrown;
        }
        assertEquals(ChatService.MSG_ROOM_NOT_FOUND, ex.getMessage());
    }

    @Test
    void joinSecretChat_wishItem_sendsWishItemIdAndReturnsRoom() {
        FakeTransport transport = FakeTransport.answering(new ChatRoom(11, ChatRoomType.GIFT_SECRET, null, 4));
        ChatService service = new ChatService(transport, new SessionHolder());

        ChatRoom room = service.joinSecretChat(4);

        assertEquals(MessageType.CHAT_JOIN_SECRET, transport.lastRequest.getType());
        assertEquals(4, ((JoinSecretChatRequest) transport.lastRequest.getPayload()).getWishItemId());
        assertEquals(ChatRoomType.GIFT_SECRET, room.getType());
    }

    @Test
    void joinSecretChat_ownerOrMissingItem_throwsRoomNotFound() {
        FakeTransport transport = FakeTransport.failing(ErrorCode.NOT_FOUND);
        ChatService service = new ChatService(transport, new SessionHolder());

        ServiceException ex = null;
        try {
            service.joinSecretChat(4);
            fail("Expected ServiceException");
        } catch (ServiceException thrown) {
            ex = thrown;
        }

        assertEquals(ChatService.MSG_ROOM_NOT_FOUND, ex.getMessage());
    }

    @Test
    void listMessages_room_returnsMessagesInServerOrder() {
        ArrayList<ChatMessage> page = new ArrayList<>();
        page.add(message(1, 10, 7, "Hi"));
        page.add(message(2, 10, 5, "Hello"));
        FakeTransport transport = FakeTransport.answering(page);
        ChatService service = new ChatService(transport, new SessionHolder());

        List<ChatMessage> messages = service.listMessages(10, null);

        ListMessagesRequest payload = (ListMessagesRequest) transport.lastRequest.getPayload();
        assertEquals(MessageType.CHAT_LIST_MESSAGES, transport.lastRequest.getType());
        assertEquals(10, payload.getRoomId());
        assertNull(payload.getBeforeMessageId());
        assertEquals(2, messages.size());
        assertEquals("Hi", messages.get(0).getBody());
    }

    @Test
    void listMessages_payloadNotAList_throwsServerError() {
        FakeTransport transport = FakeTransport.answering("not a list");
        ChatService service = new ChatService(transport, new SessionHolder());

        ServiceException ex = null;
        try {
            service.listMessages(10, null);
            fail("Expected ServiceException");
        } catch (ServiceException thrown) {
            ex = thrown;
        }

        assertEquals(ErrorCode.SERVER_ERROR, ex.getErrorCode());
    }

    @Test
    void sendMessage_validBody_returnsSavedMessage() {
        FakeTransport transport = FakeTransport.answering(message(99, 10, 5, "On my way"));
        ChatService service = new ChatService(transport, new SessionHolder());

        ChatMessage sent = service.sendMessage(10, "On my way");

        SendMessageRequest payload = (SendMessageRequest) transport.lastRequest.getPayload();
        assertEquals(MessageType.CHAT_SEND_MESSAGE, transport.lastRequest.getType());
        assertEquals(10, payload.getRoomId());
        assertEquals("On my way", payload.getBody());
        assertEquals(99, sent.getMessageId());
    }

    @Test
    void sendMessage_invalidBody_throwsValidationMessage() {
        FakeTransport transport = FakeTransport.failing(ErrorCode.VALIDATION_FAILED);
        ChatService service = new ChatService(transport, new SessionHolder());

        ServiceException ex = null;
        try {
            service.sendMessage(10, " ");
            fail("Expected ServiceException");
        } catch (ServiceException thrown) {
            ex = thrown;
        }

        assertEquals(ChatService.MSG_INVALID_MESSAGE, ex.getMessage());
    }

    @Test
    void currentUserId_loggedIn_returnsUserId() {
        SessionHolder session = new SessionHolder();
        session.setCurrentUser(new User(5, "Nada", "nada@iwish.com"));
        ChatService service = new ChatService(FakeTransport.answering(null), session);

        assertEquals(5, service.currentUserId());
    }

    @Test
    void currentUserId_loggedOut_returnsZero() {
        ChatService service = new ChatService(FakeTransport.answering(null), new SessionHolder());

        assertEquals(0, service.currentUserId());
    }

    private static ChatMessage message(long id, int roomId, int senderId, String body) {
        return new ChatMessage(id, roomId, senderId, body, Instant.now(), false);
    }

    private static final class FakeTransport implements ServerTransport {
        private final Serializable payload;
        private final ErrorCode error;
        private Request lastRequest;

        private FakeTransport(Serializable payload, ErrorCode error) {
            this.payload = payload;
            this.error = error;
        }

        static FakeTransport answering(Serializable payload) {
            return new FakeTransport(payload, null);
        }

        static FakeTransport failing(ErrorCode error) {
            return new FakeTransport(null, error);
        }

        @Override
        public Response send(Request request) {
            lastRequest = request;
            if (error != null) {
                return Response.error(request.getType(), request.getRequestId(), error, "server says no");
            }
            return Response.ok(request.getType(), request.getRequestId(), payload);
        }

        @Override
        public void connect() {
        }

        @Override
        public void close() {
        }

        @Override
        public boolean isConnected() {
            return true;
        }
    }
}
