package iwish.client.features.chat.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import iwish.client.core.SessionHolder;
import iwish.client.core.network.ServerTransport;
import iwish.client.core.network.ServiceException;
import iwish.common.chat.LeaveChatRequest;
import iwish.common.protocol.ErrorCode;
import iwish.common.protocol.MessageType;
import iwish.common.protocol.Request;
import iwish.common.protocol.Response;
import org.junit.jupiter.api.Test;

class ChatServiceLeaveTest {

    @Test
    void leaveSecretChat_sendsRoomAndClearFlag() {
        RecordingTransport transport = new RecordingTransport(null);
        new ChatService(transport, new SessionHolder()).leaveSecretChat(10, true);

        assertEquals(MessageType.CHAT_LEAVE_SECRET, transport.lastRequest.getType());
        LeaveChatRequest payload = (LeaveChatRequest) transport.lastRequest.getPayload();
        assertEquals(10, payload.getRoomId());
        assertTrue(payload.isClearHistory());
    }

    @Test
    void leaveSecretChat_withoutClear_sendsFalse() {
        RecordingTransport transport = new RecordingTransport(null);
        new ChatService(transport, new SessionHolder()).leaveSecretChat(10, false);

        assertFalse(((LeaveChatRequest) transport.lastRequest.getPayload()).isClearHistory());
    }

    @Test
    void sendMessage_readOnlyRoom_throwsReadOnlyMessage() {
        RecordingTransport transport = new RecordingTransport(ErrorCode.ROOM_READ_ONLY);
        ChatService service = new ChatService(transport, new SessionHolder());

        try {
            service.sendMessage(10, "hello");
            fail("Expected ServiceException");
        } catch (ServiceException e) {
            assertEquals(ErrorCode.ROOM_READ_ONLY, e.getErrorCode());
            assertEquals(ChatService.MSG_ROOM_READ_ONLY, e.getMessage());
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
