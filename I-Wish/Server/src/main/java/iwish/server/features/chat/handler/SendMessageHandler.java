package iwish.server.features.chat.handler;

import iwish.common.chat.ChatMessage;
import iwish.common.chat.SendMessageRequest;
import iwish.common.protocol.Request;
import iwish.common.protocol.Response;
import iwish.server.core.net.ClientHandler;
import iwish.server.core.net.RequestHandler;
import iwish.server.features.chat.application.SendMessageUseCase;
import iwish.server.features.chat.domain.ChatException;

/** CHAT_SEND_MESSAGE: payload SendMessageRequest, answer the saved ChatMessage. */
public class SendMessageHandler implements RequestHandler {
    private final SendMessageUseCase useCase;

    public SendMessageHandler(SendMessageUseCase useCase) {
        this.useCase = useCase;
    }

    @Override
    public Response handle(Request request, ClientHandler session) {
        if (!(request.getPayload() instanceof SendMessageRequest)) {
            return ChatResponses.malformed(request);
        }
        SendMessageRequest payload = (SendMessageRequest) request.getPayload();
        int userId = session.getUserId();
        try {
            ChatMessage message = useCase.send(userId, payload.getRoomId(), payload.getBody());
            return Response.ok(request.getType(), request.getRequestId(), message);
        } catch (ChatException e) {
            return ChatResponses.error(request, e);
        }
    }
}
