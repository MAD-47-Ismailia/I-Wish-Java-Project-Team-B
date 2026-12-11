package iwish.server.features.video.handler;

import iwish.common.protocol.ErrorCode;
import iwish.common.protocol.Request;
import iwish.common.protocol.Response;
import iwish.common.video.VideoChunkData;
import iwish.server.features.video.application.DownloadVideoUseCase.DownloadedVideoChunk;
import iwish.server.features.video.domain.VideoError;
import iwish.server.features.video.domain.VideoException;

final class VideoResponses {
    private VideoResponses() {
    }

    static Response malformed(Request request) {
        return Response.error(request.getType(), request.getRequestId(),
                ErrorCode.VALIDATION_FAILED, "Malformed request");
    }

    static Response error(Request request, VideoException e) {
        return Response.error(request.getType(), request.getRequestId(),
                toErrorCode(e.error()), e.getMessage());
    }

    static ErrorCode toErrorCode(VideoError error) {
        switch (error) {
            case ITEM_NOT_FOUND:
            case VIDEO_NOT_FOUND:
            case UPLOAD_NOT_FOUND:
                return ErrorCode.NOT_FOUND;
            case ITEM_NOT_FUNDED:
                return ErrorCode.ITEM_NOT_FUNDED;
            case VIDEO_ALREADY_SENT:
                return ErrorCode.VIDEO_ALREADY_SENT;
            case VIDEO_TOO_LARGE:
                return ErrorCode.VIDEO_TOO_LARGE;
            case UPLOAD_INVALID:
            case INVALID_CHUNK:
                return ErrorCode.UPLOAD_INVALID;
            case NOT_ALLOWED:
                return ErrorCode.VALIDATION_FAILED;
            default:
                return ErrorCode.SERVER_ERROR;
        }
    }

    static VideoChunkData toDto(DownloadedVideoChunk chunk) {
        return new VideoChunkData(
                chunk.videoId(),
                chunk.totalSizeBytes(),
                chunk.chunkIndex(),
                chunk.totalChunks(),
                chunk.data());
    }
}
