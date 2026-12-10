package iwish.server.features.chat.handler;

import iwish.common.chat.ChatMessage;
import iwish.common.chat.ListMessagesRequest;
import iwish.common.protocol.Request;
import iwish.common.protocol.Response;
import iwish.server.core.net.ClientHandler;
import iwish.server.core.net.RequestHandler;
import iwish.server.features.chat.application.ListMessagesUseCase;
import iwish.server.features.chat.domain.ChatException;
import java.util.ArrayList;
import java.util.List;

/** CHAT_LIST_MESSAGES: payload ListMessagesRequest, answer ArrayList of ChatMessage. */
public class ListMessagesHandler implements RequestHandler {
    private final ListMessagesUseCase useCase;

    public ListMessagesHandler(ListMessagesUseCase useCase) {
        this.useCase = useCase;
    }

    @Override
    public Response handle(Request request, ClientHandler session) {
        if (!(request.getPayload() instanceof ListMessagesRequest)) {
            return ChatResponses.malformed(request);
        }
        ListMessagesRequest payload = (ListMessagesRequest) request.getPayload();
        int userId = session.getUserId();
        try {
            List<ChatMessage> page = useCase.list(userId, payload.getRoomId(), payload.getBeforeMessageId());
            return Response.ok(request.getType(), request.getRequestId(), new ArrayList<ChatMessage>(page));
        } catch (ChatException e) {
            return ChatResponses.error(request, e);
        }
    }
}
