package iwish.server.features.chat.handler;

import iwish.common.chat.ChatRoomSummary;
import iwish.common.protocol.Request;
import iwish.common.protocol.Response;
import iwish.server.core.net.ClientHandler;
import iwish.server.core.net.RequestHandler;
import iwish.server.features.chat.application.ListRoomSummariesUseCase;
import java.util.ArrayList;

public class ListRoomsHandler implements RequestHandler {
    private final ListRoomSummariesUseCase useCase;

    public ListRoomsHandler(ListRoomSummariesUseCase useCase) {
        this.useCase = useCase;
    }

    @Override
    public Response handle(Request request, ClientHandler session) {
        ArrayList<ChatRoomSummary> result = new ArrayList<>(useCase.list(session.getUserId()));
        return Response.ok(request.getType(), request.getRequestId(), result);
    }
}
