package iwish.server.features.video.handler;

import iwish.common.protocol.Request;
import iwish.common.protocol.Response;
import iwish.common.video.StartVideoRequest;
import iwish.server.core.net.ClientHandler;
import iwish.server.core.net.RequestHandler;
import iwish.server.features.video.application.StartVideoUseCase;
import iwish.server.features.video.domain.VideoException;
import java.util.Objects;

public class StartVideoHandler implements RequestHandler {
    private final StartVideoUseCase useCase;

    public StartVideoHandler(StartVideoUseCase useCase) {
        this.useCase = Objects.requireNonNull(useCase, "useCase");
    }

    @Override
    public Response handle(Request request, ClientHandler session) {
        if (!(request.getPayload() instanceof StartVideoRequest payload)) {
            return VideoResponses.malformed(request);
        }
        try {
            String uploadId = useCase.execute(
                    session.getUserId(),
                    payload.getWishItemId(),
                    payload.getExpectedSizeBytes(),
                    payload.isByCompletionId());
            return Response.ok(request.getType(), request.getRequestId(), uploadId);
        } catch (VideoException e) {
            return VideoResponses.error(request, e);
        }
    }
}
