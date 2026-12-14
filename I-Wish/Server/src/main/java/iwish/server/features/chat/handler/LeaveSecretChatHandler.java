package iwish.server.features.chat.handler;

import iwish.common.chat.LeaveChatRequest;
import iwish.common.protocol.Request;
import iwish.common.protocol.Response;
import iwish.server.core.net.ClientHandler;
import iwish.server.core.net.RequestHandler;
import iwish.server.features.chat.application.LeaveSecretChatUseCase;
import iwish.server.features.chat.domain.ChatException;

/** CHAT_LEAVE_SECRET: payload LeaveChatRequest, answer Boolean.TRUE. */
public class LeaveSecretChatHandler implements RequestHandler {
    private final LeaveSecretChatUseCase useCase;

    public LeaveSecretChatHandler(LeaveSecretChatUseCase useCase) {
        this.useCase = useCase;
    }

    @Override
    public Response handle(Request request, ClientHandler session) {
        if (!(request.getPayload() instanceof LeaveChatRequest)) {
            return ChatResponses.malformed(request);
        }
        LeaveChatRequest payload = (LeaveChatRequest) request.getPayload();
        try {
            useCase.leave(session.getUserId(), payload.getRoomId(), payload.isClearHistory());
            return Response.ok(request.getType(), request.getRequestId(), Boolean.TRUE);
        } catch (ChatException e) {
            return ChatResponses.error(request, e);
        }
    }
}
