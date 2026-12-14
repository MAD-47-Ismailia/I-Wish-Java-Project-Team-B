package iwish.server.features.chat.handler;

import iwish.common.chat.DeleteMessageRequest;
import iwish.common.protocol.Request;
import iwish.common.protocol.Response;
import iwish.server.core.net.ClientHandler;
import iwish.server.core.net.RequestHandler;
import iwish.server.features.chat.application.DeleteMessageUseCase;
import iwish.server.features.chat.domain.ChatException;

/** CHAT_DELETE_MESSAGE: payload DeleteMessageRequest, answer Boolean.TRUE. */
public class DeleteMessageHandler implements RequestHandler {
    private final DeleteMessageUseCase useCase;

    public DeleteMessageHandler(DeleteMessageUseCase useCase) {
        this.useCase = useCase;
    }

    @Override
    public Response handle(Request request, ClientHandler session) {
        if (!(request.getPayload() instanceof DeleteMessageRequest)) {
            return ChatResponses.malformed(request);
        }
        DeleteMessageRequest payload = (DeleteMessageRequest) request.getPayload();
        try {
            useCase.delete(session.getUserId(), payload.getRoomId(), payload.getMessageId());
            return Response.ok(request.getType(), request.getRequestId(), Boolean.TRUE);
        } catch (ChatException e) {
            return ChatResponses.error(request, e);
        }
    }
}
