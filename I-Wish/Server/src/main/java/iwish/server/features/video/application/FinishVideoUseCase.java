package iwish.server.features.video.application;

import iwish.server.features.video.domain.UploadSession;
import iwish.server.features.video.domain.UploadSessionStore;
import iwish.server.features.video.domain.VideoError;
import iwish.server.features.video.domain.VideoException;
import iwish.server.features.video.domain.VideoNotifier;
import iwish.server.features.video.domain.VideoRepository;
import iwish.server.features.video.domain.VideoRepository.VideoRecord;
import iwish.server.features.video.domain.VideoStorage;
import iwish.server.features.video.domain.VideoTransactionRunner;
import iwish.server.features.wishlist.api.WishlistApi;
import java.io.IOException;
import java.util.Objects;

public final class FinishVideoUseCase {
    private final UploadSessionStore sessionStore;
    private final VideoStorage videoStorage;
    private final WishlistApi wishlistApi;
    private final VideoRepository videoRepository;
    private final VideoNotifier videoNotifier;
    private final VideoTransactionRunner transactionRunner;

    public FinishVideoUseCase(UploadSessionStore sessionStore,
                              VideoStorage videoStorage,
                              WishlistApi wishlistApi,
                              VideoRepository videoRepository,
                              VideoNotifier videoNotifier,
                              VideoTransactionRunner transactionRunner) {
        this.sessionStore = Objects.requireNonNull(sessionStore, "sessionStore");
        this.videoStorage = Objects.requireNonNull(videoStorage, "videoStorage");
        this.wishlistApi = Objects.requireNonNull(wishlistApi, "wishlistApi");
        this.videoRepository = Objects.requireNonNull(videoRepository, "videoRepository");
        this.videoNotifier = Objects.requireNonNull(videoNotifier, "videoNotifier");
        this.transactionRunner = Objects.requireNonNull(transactionRunner, "transactionRunner");
    }

    public int execute(int callerId, String uploadId) {
        UploadSession session = sessionStore.find(uploadId)
                .orElseThrow(() -> new VideoException(VideoError.UPLOAD_NOT_FOUND));
        if (session.getUploaderId() != callerId) {
            throw new VideoException(VideoError.NOT_ALLOWED, "Upload session belongs to another user.");
        }
        sessionStore.remove(uploadId);

        if (!session.isComplete()) {
            cleanupTempQuietly(uploadId);
            throw new VideoException(VideoError.UPLOAD_INVALID, "Upload is incomplete.");
        }

        String finalPath;
        try {
            finalPath = videoStorage.finalizeMp4(uploadId, session.getExpectedSizeBytes());
        } catch (IOException | IllegalArgumentException invalidVideo) {
            cleanupTempQuietly(uploadId);
            throw new VideoException(VideoError.UPLOAD_INVALID, invalidVideo.getMessage());
        }

        int wishItemId = session.getWishItemId();
        CompletionResult result = transactionRunner.inTransaction(() -> {
            if (!wishlistApi.markBought(wishItemId)) {
                throw new VideoException(VideoError.VIDEO_ALREADY_SENT);
            }
            int videoId = videoRepository.insert(wishItemId, callerId, finalPath, session.getExpectedSizeBytes());
            VideoRecord saved = videoRepository.findByWishItemId(wishItemId)
                    .orElseThrow(() -> new VideoException(VideoError.VIDEO_NOT_FOUND));
            int ownerId = wishlistApi.findOwnerId(wishItemId)
                    .orElseThrow(() -> new VideoException(VideoError.ITEM_NOT_FOUND));
            String itemName = wishlistApi.findItemName(wishItemId).orElse("Gift item");
            return new CompletionResult(videoId, saved.completionId(), ownerId, itemName);
        });

        videoNotifier.notifyGiftReceived(result.ownerId(), result.completionId(), result.itemName());
        return result.videoId();
    }

    private void cleanupTempQuietly(String uploadId) {
        try {
            videoStorage.deleteTemp(uploadId);
        } catch (IOException ignored) {
            // Best-effort cleanup of temp upload file
        }
    }

    private record CompletionResult(int videoId, int completionId, int ownerId, String itemName) {}
}
