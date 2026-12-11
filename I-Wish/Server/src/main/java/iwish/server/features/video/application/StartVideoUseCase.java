package iwish.server.features.video.application;

import iwish.server.features.video.domain.ContributorLookup;
import iwish.server.features.video.domain.UploadSession;
import iwish.server.features.video.domain.UploadSessionStore;
import iwish.server.features.video.domain.VideoError;
import iwish.server.features.video.domain.VideoException;
import iwish.server.features.video.domain.VideoRepository;
import iwish.server.features.video.domain.VideoTransactionRunner;
import iwish.server.features.wishlist.api.WishlistApi;
import iwish.server.features.wishlist.domain.WishItemStatus;
import java.util.Objects;
import java.util.UUID;

public final class StartVideoUseCase {
    private final WishlistApi wishlistApi;
    private final ContributorLookup contributorLookup;
    private final VideoRepository videoRepository;
    private final UploadSessionStore sessionStore;
    private final VideoTransactionRunner transactionRunner;

    public StartVideoUseCase(WishlistApi wishlistApi,
                             ContributorLookup contributorLookup,
                             VideoRepository videoRepository,
                             UploadSessionStore sessionStore) {
        this(wishlistApi, contributorLookup, videoRepository, sessionStore, VideoTransactionRunner.DIRECT);
    }

    public StartVideoUseCase(WishlistApi wishlistApi,
                             ContributorLookup contributorLookup,
                             VideoRepository videoRepository,
                             UploadSessionStore sessionStore,
                             VideoTransactionRunner transactionRunner) {
        this.wishlistApi = Objects.requireNonNull(wishlistApi, "wishlistApi");
        this.contributorLookup = Objects.requireNonNull(contributorLookup, "contributorLookup");
        this.videoRepository = Objects.requireNonNull(videoRepository, "videoRepository");
        this.sessionStore = Objects.requireNonNull(sessionStore, "sessionStore");
        this.transactionRunner = Objects.requireNonNull(transactionRunner, "transactionRunner");
    }

    public String execute(int callerId, int wishItemId, int expectedSizeBytes) {
        if (expectedSizeBytes > UploadSession.MAX_BYTES) {
            throw new VideoException(VideoError.VIDEO_TOO_LARGE);
        }
        if (expectedSizeBytes <= 0) {
            throw new VideoException(VideoError.UPLOAD_INVALID, "Video size must be between 1 byte and 20MB");
        }
        transactionRunner.inTransaction(() -> {
            WishItemStatus status = wishlistApi.findStatus(wishItemId)
                    .orElseThrow(() -> new VideoException(VideoError.ITEM_NOT_FOUND));
            if (status != WishItemStatus.FUNDED) {
                throw new VideoException(VideoError.ITEM_NOT_FUNDED);
            }
            if (videoRepository.existsByWishItemId(wishItemId)) {
                throw new VideoException(VideoError.VIDEO_ALREADY_SENT);
            }
            if (!contributorLookup.isContributor(wishItemId, callerId)) {
                throw new VideoException(VideoError.NOT_ALLOWED, "Only contributors can upload the gift video.");
            }
            return null;
        });
        String uploadId = UUID.randomUUID().toString();
        UploadSession session = new UploadSession(uploadId, wishItemId, callerId, expectedSizeBytes);
        sessionStore.put(session);
        return uploadId;
    }
}
