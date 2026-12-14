package iwish.client.features.video.application;

import iwish.client.core.navigation.VideoScreenArgs;
import iwish.client.core.network.ServerTransport;
import iwish.client.core.network.ServiceException;
import iwish.common.protocol.ErrorCode;
import iwish.common.protocol.MessageType;
import iwish.common.protocol.Request;
import iwish.common.protocol.Response;
import iwish.common.video.DownloadVideoRequest;
import iwish.common.video.FinishVideoRequest;
import iwish.common.video.StartVideoRequest;
import iwish.common.video.VideoChunkData;
import iwish.common.video.VideoChunkRequest;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import java.util.function.DoubleConsumer;

public final class VideoService {

    public static final int CHUNK_SIZE_BYTES = VideoFileValidator.CHUNK_SIZE_BYTES;

    public static final String MSG_NOT_SIGNED_IN = "Please sign in first.";
    public static final String MSG_NOT_FOUND = "This gift video or wish item is no longer available.";
    public static final String MSG_ITEM_NOT_FUNDED = "A gift video can only be uploaded once the wish item is fully funded.";
    public static final String MSG_VIDEO_ALREADY_SENT = "A gift video has already been uploaded for this item.";
    public static final String MSG_VIDEO_TOO_LARGE = VideoFileValidator.MSG_TOO_LARGE;
    public static final String MSG_UPLOAD_INVALID = "Video upload could not be verified. Please choose a valid MP4 file.";
    public static final String MSG_NOT_ALLOWED = "You do not have permission to access this gift video.";
    public static final String MSG_SERVER_ERROR = "Something went wrong on the server. Please try again.";

    private final ServerTransport connection;
    private final VideoFileValidator validator;

    public VideoService(ServerTransport connection) {
        this(connection, new VideoFileValidator());
    }

    public VideoService(ServerTransport connection, VideoFileValidator validator) {
        this.connection = Objects.requireNonNull(connection, "connection");
        this.validator = Objects.requireNonNull(validator, "validator");
    }

    public int uploadVideo(int wishItemId, Path file, DoubleConsumer progressListener) {
        return uploadVideo(VideoScreenArgs.forWishItem(wishItemId, ""), file, progressListener);
    }

    public int uploadVideo(VideoScreenArgs target, Path file, DoubleConsumer progressListener) {
        Objects.requireNonNull(target, "target");
        String validationError = validator.validate(file);
        if (validationError != null) {
            throw new ServiceException(ErrorCode.VALIDATION_FAILED, validationError);
        }

        int expectedSizeBytes;
        try {
            expectedSizeBytes = (int) Files.size(file);
        } catch (IOException ex) {
            throw new ServiceException(ErrorCode.UPLOAD_INVALID, VideoFileValidator.MSG_NOT_READABLE);
        }

        String uploadId = startUpload(target, expectedSizeBytes);
        sendChunks(file, uploadId, expectedSizeBytes, progressListener);
        return finishUpload(uploadId);
    }

    public Path downloadVideo(int wishItemId, DoubleConsumer progressListener) {
        return downloadVideo(VideoScreenArgs.forWishItem(wishItemId, ""), progressListener);
    }

    public Path downloadVideo(VideoScreenArgs target, DoubleConsumer progressListener) {
        Objects.requireNonNull(target, "target");
        try {
            Path tempFile = Files.createTempFile("iwish-video-" + target.getTargetId() + "-", ".mp4");
            return downloadVideo(target, tempFile, progressListener);
        } catch (IOException ex) {
            throw new ServiceException(ErrorCode.SERVER_ERROR, MSG_SERVER_ERROR);
        }
    }

    public Path downloadVideo(int wishItemId, Path targetFile, DoubleConsumer progressListener) {
        return downloadVideo(VideoScreenArgs.forWishItem(wishItemId, ""), targetFile, progressListener);
    }

    public Path downloadVideo(VideoScreenArgs target, Path targetFile, DoubleConsumer progressListener) {
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(targetFile, "targetFile");
        VideoChunkData firstChunk = fetchChunk(target, 0);
        int totalChunks = firstChunk.getTotalChunks();
        if (totalChunks <= 0) {
            throw new ServiceException(ErrorCode.SERVER_ERROR, MSG_SERVER_ERROR);
        }

        try {
            Path parent = targetFile.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            try (OutputStream out = Files.newOutputStream(targetFile)) {
                writeChunk(out, firstChunk);
                reportProgress(progressListener, 1, totalChunks);
                for (int chunkIndex = 1; chunkIndex < totalChunks; chunkIndex++) {
                    VideoChunkData chunk = fetchChunk(target, chunkIndex);
                    if (chunk.getChunkIndex() != chunkIndex) {
                        throw new ServiceException(ErrorCode.SERVER_ERROR, MSG_SERVER_ERROR);
                    }
                    writeChunk(out, chunk);
                    reportProgress(progressListener, chunkIndex + 1, totalChunks);
                }
            }
            return targetFile;
        } catch (ServiceException ex) {
            deleteQuietly(targetFile);
            throw ex;
        } catch (IOException ex) {
            deleteQuietly(targetFile);
            throw new ServiceException(ErrorCode.SERVER_ERROR, MSG_SERVER_ERROR);
        }
    }

    private String startUpload(VideoScreenArgs target, int expectedSizeBytes) {
        StartVideoRequest payload = target.isByCompletionId()
                ? StartVideoRequest.forCompletion(target.getTargetId(), expectedSizeBytes)
                : new StartVideoRequest(target.getTargetId(), expectedSizeBytes);
        Response response = connection.send(Request.of(MessageType.VIDEO_START, payload));
        checkSuccess(response);
        if (response.getPayload() instanceof String uploadId && !uploadId.isBlank()) {
            return uploadId;
        }
        throw new ServiceException(ErrorCode.SERVER_ERROR, MSG_SERVER_ERROR);
    }

    private void sendChunks(Path file, String uploadId, int expectedSizeBytes, DoubleConsumer progressListener) {
        try (InputStream in = Files.newInputStream(file)) {
            int chunkIndex = 0;
            int sentBytes = 0;
            while (sentBytes < expectedSizeBytes) {
                byte[] chunk = in.readNBytes(CHUNK_SIZE_BYTES);
                if (chunk.length == 0) {
                    throw new ServiceException(ErrorCode.UPLOAD_INVALID, MSG_UPLOAD_INVALID);
                }
                Response response = connection.send(Request.of(
                        MessageType.VIDEO_CHUNK, new VideoChunkRequest(uploadId, chunkIndex, chunk)));
                checkSuccess(response);
                sentBytes += chunk.length;
                chunkIndex++;
                reportProgress(progressListener, sentBytes, expectedSizeBytes);
            }
        } catch (IOException ex) {
            throw new ServiceException(ErrorCode.UPLOAD_INVALID, VideoFileValidator.MSG_NOT_READABLE);
        }
    }

    private int finishUpload(String uploadId) {
        Response response = connection.send(Request.of(
                MessageType.VIDEO_FINISH, new FinishVideoRequest(uploadId)));
        checkSuccess(response);
        if (response.getPayload() instanceof Integer videoId) {
            return videoId;
        }
        throw new ServiceException(ErrorCode.SERVER_ERROR, MSG_SERVER_ERROR);
    }

    private VideoChunkData fetchChunk(VideoScreenArgs target, int chunkIndex) {
        DownloadVideoRequest payload = target.isByCompletionId()
                ? DownloadVideoRequest.forCompletion(target.getTargetId(), chunkIndex)
                : new DownloadVideoRequest(target.getTargetId(), chunkIndex);
        Response response = connection.send(Request.of(MessageType.VIDEO_DOWNLOAD, payload));
        checkSuccess(response);
        if (response.getPayload() instanceof VideoChunkData chunkData && chunkData.getData() != null) {
            return chunkData;
        }
        throw new ServiceException(ErrorCode.SERVER_ERROR, MSG_SERVER_ERROR);
    }

    private static void writeChunk(OutputStream out, VideoChunkData chunk) throws IOException {
        byte[] data = chunk.getData();
        if (data == null || data.length == 0) {
            throw new ServiceException(ErrorCode.SERVER_ERROR, MSG_SERVER_ERROR);
        }
        out.write(data);
    }

    private static void reportProgress(DoubleConsumer listener, long current, long total) {
        if (listener == null || total <= 0) {
            return;
        }
        double ratio = Math.max(0.0, Math.min(1.0, (double) current / total));
        listener.accept(ratio);
    }

    private static void deleteQuietly(Path path) {
        try {
            Files.deleteIfExists(path);
        } catch (IOException ignored) {
        }
    }

    private static void checkSuccess(Response response) {
        if (response.isSuccess()) {
            return;
        }
        ErrorCode code = response.getError();
        if (code == null) {
            throw new ServiceException(ErrorCode.SERVER_ERROR, MSG_SERVER_ERROR);
        }
        switch (code) {
            case NOT_AUTHENTICATED:
                throw new ServiceException(code, MSG_NOT_SIGNED_IN);
            case NOT_FOUND:
                throw new ServiceException(code, MSG_NOT_FOUND);
            case ITEM_NOT_FUNDED:
                throw new ServiceException(code, MSG_ITEM_NOT_FUNDED);
            case VIDEO_ALREADY_SENT:
                throw new ServiceException(code, MSG_VIDEO_ALREADY_SENT);
            case VIDEO_TOO_LARGE:
                throw new ServiceException(code, MSG_VIDEO_TOO_LARGE);
            case UPLOAD_INVALID:
                throw new ServiceException(code, MSG_UPLOAD_INVALID);
            case VALIDATION_FAILED:
                throw new ServiceException(code, MSG_NOT_ALLOWED);
            default:
                throw new ServiceException(code, MSG_SERVER_ERROR);
        }
    }
}
