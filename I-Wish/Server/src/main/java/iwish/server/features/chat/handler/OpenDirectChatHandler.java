package iwish.server.features.chat.handler;

import iwish.common.chat.OpenDirectChatRequest;
import iwish.common.protocol.Request;
import iwish.common.protocol.Response;
import iwish.server.core.net.ClientHandler;
import iwish.server.core.net.RequestHandler;
import iwish.server.features.chat.application.OpenDirectChatUseCase;
import iwish.server.features.chat.domain.ChatException;
import iwish.server.features.chat.domain.ChatRoomRecord;

/** CHAT_OPEN_DIRECT: payload OpenDirectChatRequest, answer ChatRoom. */
public class OpenDirectChatHandler implements RequestHandler {
    private final OpenDirectChatUseCase useCase;

    public OpenDirectChatHandler(OpenDirectChatUseCase useCase) {
        this.useCase = useCase;
    }

    @Override
    public Response handle(Request request, ClientHandler session) {
        if (!(request.getPayload() instanceof OpenDirectChatRequest)) {
            return ChatResponses.malformed(request);
        }
        OpenDirectChatRequest payload = (OpenDirectChatRequest) request.getPayload();
        int userId = session.getUserId();
        try {
            ChatRoomRecord room = useCase.open(userId, payload.getFriendId());
            return Response.ok(request.getType(), request.getRequestId(), ChatResponses.toDto(room, userId));
        } catch (ChatException e) {
            return ChatResponses.error(request, e);
        }
    }
}
