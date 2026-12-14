package iwish.server.features.chat.handler;

import iwish.common.chat.DeleteChatRequest;
import iwish.common.protocol.Request;
import iwish.common.protocol.Response;
import iwish.server.core.net.ClientHandler;
import iwish.server.core.net.RequestHandler;
import iwish.server.features.chat.application.DeleteChatUseCase;
import iwish.server.features.chat.domain.ChatException;

/** CHAT_DELETE_CHAT: payload DeleteChatRequest, answer Boolean.TRUE. Only the caller's history is cleared. */
public class DeleteChatHandler implements RequestHandler {
    private final DeleteChatUseCase useCase;

    public DeleteChatHandler(DeleteChatUseCase useCase) {
        this.useCase = useCase;
    }

    @Override
    public Response handle(Request request, ClientHandler session) {
        if (!(request.getPayload() instanceof DeleteChatRequest)) {
            return ChatResponses.malformed(request);
        }
        try {
            useCase.delete(session.getUserId(), ((DeleteChatRequest) request.getPayload()).getRoomId());
            return Response.ok(request.getType(), request.getRequestId(), Boolean.TRUE);
        } catch (ChatException e) {
            return ChatResponses.error(request, e);
        }
    }
}
