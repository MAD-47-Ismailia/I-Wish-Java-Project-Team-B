package iwish.server.features.video.handler;

import iwish.common.protocol.Request;
import iwish.common.protocol.Response;
import iwish.common.video.DownloadVideoRequest;
import iwish.server.core.net.ClientHandler;
import iwish.server.core.net.RequestHandler;
import iwish.server.features.video.application.DownloadVideoUseCase;
import iwish.server.features.video.application.DownloadVideoUseCase.DownloadedVideoChunk;
import iwish.server.features.video.domain.VideoException;
import java.util.Objects;

public class DownloadVideoHandler implements RequestHandler {
    private final DownloadVideoUseCase useCase;

    public DownloadVideoHandler(DownloadVideoUseCase useCase) {
        this.useCase = Objects.requireNonNull(useCase, "useCase");
    }

    @Override
    public Response handle(Request request, ClientHandler session) {
        if (!(request.getPayload() instanceof DownloadVideoRequest payload)) {
            return VideoResponses.malformed(request);
        }
        try {
            DownloadedVideoChunk chunk = useCase.executeChunk(
                    session.getUserId(),
                    payload.getWishItemId(),
                    payload.getChunkIndex(),
                    payload.isByCompletionId());
            return Response.ok(request.getType(), request.getRequestId(), VideoResponses.toDto(chunk));
        } catch (VideoException e) {
            return VideoResponses.error(request, e);
        }
    }
}
