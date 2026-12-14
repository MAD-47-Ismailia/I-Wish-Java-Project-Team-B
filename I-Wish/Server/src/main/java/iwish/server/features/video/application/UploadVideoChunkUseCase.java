package iwish.server.features.video.application;

import iwish.server.features.video.data.VideoDataException;
import iwish.server.features.video.domain.UploadSession;
import iwish.server.features.video.domain.UploadSessionStore;
import iwish.server.features.video.domain.VideoError;
import iwish.server.features.video.domain.VideoException;
import iwish.server.features.video.domain.VideoStorage;
import java.io.IOException;
import java.util.Objects;

public final class UploadVideoChunkUseCase {
    private final UploadSessionStore sessionStore;
    private final VideoStorage videoStorage;

    public UploadVideoChunkUseCase(UploadSessionStore sessionStore, VideoStorage videoStorage) {
        this.sessionStore = Objects.requireNonNull(sessionStore, "sessionStore");
        this.videoStorage = Objects.requireNonNull(videoStorage, "videoStorage");
    }

    public void execute(int callerId, String uploadId, int chunkIndex, byte[] data) {
        UploadSession session = sessionStore.find(uploadId)
                .orElseThrow(() -> new VideoException(VideoError.UPLOAD_NOT_FOUND));
        if (session.getUploaderId() != callerId) {
            throw new VideoException(VideoError.NOT_ALLOWED, "Upload session belongs to another user.");
        }
        synchronized (session) {
            if (session.isClosed()) {
                throw new VideoException(VideoError.UPLOAD_NOT_FOUND);
            }
            try {
                session.acceptedChunk(chunkIndex, data);
                session.touch(sessionStore.currentInstant());
                videoStorage.appendTempChunk(uploadId, data);
            } catch (IllegalArgumentException | IllegalStateException invalidChunk) {
                throw new VideoException(VideoError.INVALID_CHUNK, invalidChunk.getMessage());
            } catch (IOException ioFailure) {
                throw new VideoDataException("Failed to write video chunk for upload " + uploadId, ioFailure);
            }
        }
    }
}
