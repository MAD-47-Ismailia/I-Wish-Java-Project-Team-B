package iwish.server.features.video.handler;

import iwish.common.protocol.Request;
import iwish.common.protocol.Response;
import iwish.common.video.FinishVideoRequest;
import iwish.server.core.net.ClientHandler;
import iwish.server.core.net.RequestHandler;
import iwish.server.features.video.application.FinishVideoUseCase;
import iwish.server.features.video.domain.VideoException;
import java.util.Objects;

public class FinishVideoHandler implements RequestHandler {
    private final FinishVideoUseCase useCase;

    public FinishVideoHandler(FinishVideoUseCase useCase) {
        this.useCase = Objects.requireNonNull(useCase, "useCase");
    }

    @Override
    public Response handle(Request request, ClientHandler session) {
        if (!(request.getPayload() instanceof FinishVideoRequest payload)) {
            return VideoResponses.malformed(request);
        }
        try {
            int videoId = useCase.execute(session.getUserId(), payload.getUploadId());
            return Response.ok(request.getType(), request.getRequestId(), videoId);
        } catch (VideoException e) {
            return VideoResponses.error(request, e);
        }
    }
}
