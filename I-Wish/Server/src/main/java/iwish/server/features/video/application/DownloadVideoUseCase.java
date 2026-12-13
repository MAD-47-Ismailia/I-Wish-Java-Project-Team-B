package iwish.server.features.video.application;

import iwish.server.features.video.data.VideoDataException;
import iwish.server.features.video.domain.ContributorLookup;
import iwish.server.features.video.domain.UploadSession;
import iwish.server.features.video.domain.VideoError;
import iwish.server.features.video.domain.VideoException;
import iwish.server.features.video.domain.VideoRepository;
import iwish.server.features.video.domain.VideoRepository.VideoRecord;
import iwish.server.features.video.domain.VideoStorage;
import iwish.server.features.video.domain.VideoTransactionRunner;
import iwish.server.features.wishlist.api.WishlistApi;
import java.io.IOException;
import java.util.Objects;

public final class DownloadVideoUseCase {
    private final VideoRepository videoRepository;
    private final WishlistApi wishlistApi;
    private final ContributorLookup contributorLookup;
    private final VideoStorage videoStorage;
    private final VideoTransactionRunner transactionRunner;

    public DownloadVideoUseCase(VideoRepository videoRepository,
                                WishlistApi wishlistApi,
                                ContributorLookup contributorLookup,
                                VideoStorage videoStorage) {
        this(videoRepository, wishlistApi, contributorLookup, videoStorage, VideoTransactionRunner.DIRECT);
    }

    public DownloadVideoUseCase(VideoRepository videoRepository,
                                WishlistApi wishlistApi,
                                ContributorLookup contributorLookup,
                                VideoStorage videoStorage,
                                VideoTransactionRunner transactionRunner) {
        this.videoRepository = Objects.requireNonNull(videoRepository, "videoRepository");
        this.wishlistApi = Objects.requireNonNull(wishlistApi, "wishlistApi");
        this.contributorLookup = Objects.requireNonNull(contributorLookup, "contributorLookup");
        this.videoStorage = Objects.requireNonNull(videoStorage, "videoStorage");
        this.transactionRunner = Objects.requireNonNull(transactionRunner, "transactionRunner");
    }

    public DownloadedVideo execute(int callerId, int wishItemId) {
        VideoRecord video = authorizeVideo(callerId, wishItemId, false);
        try {
            byte[] content = videoStorage.readVideo(video.filePath());
            return new DownloadedVideo(video.videoId(), video.sizeBytes(), content);
        } catch (IOException e) {
            throw new VideoDataException("Could not read gift video file for wish item " + wishItemId, e);
        }
    }

    public DownloadedVideoChunk executeChunk(int callerId, int wishItemId, int chunkIndex) {
        return executeChunk(callerId, wishItemId, chunkIndex, false);
    }

    public DownloadedVideoChunk executeChunk(int callerId, int targetId, int chunkIndex, boolean byCompletionId) {
        if (chunkIndex < 0) {
            throw new VideoException(VideoError.INVALID_CHUNK, "Chunk index must not be negative.");
        }
        VideoRecord video = authorizeVideo(callerId, targetId, byCompletionId);
        int totalChunks = (video.sizeBytes() + UploadSession.CHUNK_BYTES - 1) / UploadSession.CHUNK_BYTES;
        if (totalChunks == 0 || chunkIndex >= totalChunks) {
            throw new VideoException(VideoError.INVALID_CHUNK, "Chunk index out of range: " + chunkIndex);
        }
        long offset = (long) chunkIndex * UploadSession.CHUNK_BYTES;
        try {
            byte[] data = videoStorage.readChunk(video.filePath(), offset, UploadSession.CHUNK_BYTES);
            return new DownloadedVideoChunk(video.videoId(), video.sizeBytes(), chunkIndex, totalChunks, data);
        } catch (IOException e) {
            throw new VideoDataException("Could not read gift video chunk for wish item " + video.wishItemId(), e);
        }
    }

    private VideoRecord authorizeVideo(int callerId, int targetId, boolean byCompletionId) {
        return transactionRunner.inTransaction(() -> {
            int wishItemId = byCompletionId
                    ? videoRepository.findWishItemIdByCompletionId(targetId)
                            .orElseThrow(() -> new VideoException(VideoError.VIDEO_NOT_FOUND))
                    : targetId;
            VideoRecord video = videoRepository.findByWishItemId(wishItemId)
                    .orElseThrow(() -> new VideoException(VideoError.VIDEO_NOT_FOUND));
            int ownerId = wishlistApi.findOwnerId(wishItemId)
                    .orElseThrow(() -> new VideoException(VideoError.ITEM_NOT_FOUND));
            if (callerId != ownerId && !contributorLookup.isContributor(wishItemId, callerId)) {
                throw new VideoException(VideoError.NOT_ALLOWED, "Only the owner or contributors can download this video.");
            }
            return video;
        });
    }

    public record DownloadedVideo(int videoId, int sizeBytes, byte[] content) {}

    public record DownloadedVideoChunk(
            int videoId,
            int totalSizeBytes,
            int chunkIndex,
            int totalChunks,
            byte[] data) {}
}
