package iwish.server.features.video.handler;

import iwish.common.protocol.Request;
import iwish.common.protocol.Response;
import iwish.common.video.VideoChunkRequest;
import iwish.server.core.net.ClientHandler;
import iwish.server.core.net.RequestHandler;
import iwish.server.features.video.application.UploadVideoChunkUseCase;
import iwish.server.features.video.domain.VideoException;
import java.util.Objects;

public class VideoChunkHandler implements RequestHandler {
    private final UploadVideoChunkUseCase useCase;

    public VideoChunkHandler(UploadVideoChunkUseCase useCase) {
        this.useCase = Objects.requireNonNull(useCase, "useCase");
    }

    @Override
    public Response handle(Request request, ClientHandler session) {
        if (!(request.getPayload() instanceof VideoChunkRequest payload)) {
            return VideoResponses.malformed(request);
        }
        try {
            useCase.execute(
                    session.getUserId(),
                    payload.getUploadId(),
                    payload.getChunkIndex(),
                    payload.getData());
            return Response.ok(request.getType(), request.getRequestId());
        } catch (VideoException e) {
            return VideoResponses.error(request, e);
        }
    }
}
