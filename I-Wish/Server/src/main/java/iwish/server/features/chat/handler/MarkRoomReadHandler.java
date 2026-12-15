package iwish.server.features.chat.handler;

import iwish.common.protocol.Request;
import iwish.common.protocol.Response;
import iwish.server.core.net.ClientHandler;
import iwish.server.core.net.RequestHandler;
import iwish.server.features.chat.application.MarkRoomReadUseCase;
import iwish.server.features.chat.domain.ChatException;

public class MarkRoomReadHandler implements RequestHandler {
    private final MarkRoomReadUseCase useCase;

    public MarkRoomReadHandler(MarkRoomReadUseCase useCase) {
        this.useCase = useCase;
    }

    @Override
    public Response handle(Request request, ClientHandler session) {
        if (!(request.getPayload() instanceof Integer)) {
            return ChatResponses.malformed(request);
        }
        try {
            useCase.markRead(session.getUserId(), (Integer) request.getPayload());
            return Response.ok(request.getType(), request.getRequestId(), Boolean.TRUE);
        } catch (ChatException e) {
            return ChatResponses.error(request, e);
        }
    }
}
