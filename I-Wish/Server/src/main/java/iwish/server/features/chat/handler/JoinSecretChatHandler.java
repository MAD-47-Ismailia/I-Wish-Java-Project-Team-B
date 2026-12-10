package iwish.server.features.chat.handler;

import iwish.common.chat.JoinSecretChatRequest;
import iwish.common.protocol.Request;
import iwish.common.protocol.Response;
import iwish.server.core.net.ClientHandler;
import iwish.server.core.net.RequestHandler;
import iwish.server.features.chat.application.JoinSecretChatUseCase;
import iwish.server.features.chat.domain.ChatException;
import iwish.server.features.chat.domain.ChatRoomRecord;

/** CHAT_JOIN_SECRET: payload JoinSecretChatRequest, answer ChatRoom. */
public class JoinSecretChatHandler implements RequestHandler {
    private final JoinSecretChatUseCase useCase;

    public JoinSecretChatHandler(JoinSecretChatUseCase useCase) {
        this.useCase = useCase;
    }

    @Override
    public Response handle(Request request, ClientHandler session) {
        if (!(request.getPayload() instanceof JoinSecretChatRequest)) {
            return ChatResponses.malformed(request);
        }
        JoinSecretChatRequest payload = (JoinSecretChatRequest) request.getPayload();
        int userId = session.getUserId();
        try {
            ChatRoomRecord room = useCase.join(userId, payload.getWishItemId());
            return Response.ok(request.getType(), request.getRequestId(), ChatResponses.toDto(room, userId));
        } catch (ChatException e) {
            return ChatResponses.error(request, e);
        }
    }
}
