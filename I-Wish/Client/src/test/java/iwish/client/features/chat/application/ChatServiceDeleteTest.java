package iwish.client.features.chat.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.fail;

import iwish.client.core.SessionHolder;
import iwish.client.core.network.ServerTransport;
import iwish.client.core.network.ServiceException;
import iwish.common.chat.DeleteChatRequest;
import iwish.common.chat.DeleteMessageRequest;
import iwish.common.protocol.ErrorCode;
import iwish.common.protocol.MessageType;
import iwish.common.protocol.Request;
import iwish.common.protocol.Response;
import org.junit.jupiter.api.Test;

class ChatServiceDeleteTest {

    @Test
    void deleteMessage_sendsRoomAndMessageId() {
        RecordingTransport transport = new RecordingTransport(null);
        new ChatService(transport, new SessionHolder()).deleteMessage(10, 55L);

        assertEquals(MessageType.CHAT_DELETE_MESSAGE, transport.lastRequest.getType());
        DeleteMessageRequest payload = (DeleteMessageRequest) transport.lastRequest.getPayload();
        assertEquals(10, payload.getRoomId());
        assertEquals(55L, payload.getMessageId());
    }

    @Test
    void deleteChat_sendsRoomId() {
        RecordingTransport transport = new RecordingTransport(null);
        new ChatService(transport, new SessionHolder()).deleteChat(10);

        assertEquals(MessageType.CHAT_DELETE_CHAT, transport.lastRequest.getType());
        assertEquals(10, ((DeleteChatRequest) transport.lastRequest.getPayload()).getRoomId());
    }

    @Test
    void deleteMessage_notFound_throwsFriendlyMessage() {
        RecordingTransport transport = new RecordingTransport(ErrorCode.NOT_FOUND);
        ChatService service = new ChatService(transport, new SessionHolder());

        try {
            service.deleteMessage(10, 55L);
            fail("Expected ServiceException");
        } catch (ServiceException e) {
            assertEquals(ErrorCode.NOT_FOUND, e.getErrorCode());
            assertEquals(ChatService.MSG_ROOM_NOT_FOUND, e.getMessage());
        }
    }

    private static final class RecordingTransport implements ServerTransport {
        private final ErrorCode error;
        private Request lastRequest;

        private RecordingTransport(ErrorCode error) {
            this.error = error;
        }

        @Override
        public Response send(Request request) {
            lastRequest = request;
            if (error != null) {
                return Response.error(request.getType(), request.getRequestId(), error, "server says no");
            }
            return Response.ok(request.getType(), request.getRequestId(), Boolean.TRUE);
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
