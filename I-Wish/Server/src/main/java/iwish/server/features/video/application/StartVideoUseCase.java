package iwish.server.features.video.application;

import iwish.server.features.video.domain.ContributorLookup;
import iwish.server.features.video.domain.UploadSession;
import iwish.server.features.video.domain.UploadSessionStore;
import iwish.server.features.video.domain.VideoError;
import iwish.server.features.video.domain.VideoException;
import iwish.server.features.video.domain.VideoRepository;
import iwish.server.features.wishlist.api.WishlistApi;
import iwish.server.features.wishlist.domain.WishItemStatus;
import java.util.Objects;
import java.util.UUID;

public final class StartVideoUseCase {
    private final WishlistApi wishlistApi;
    private final ContributorLookup contributorLookup;
    private final VideoRepository videoRepository;
    private final UploadSessionStore sessionStore;

    public StartVideoUseCase(WishlistApi wishlistApi,
                             ContributorLookup contributorLookup,
                             VideoRepository videoRepository,
                             UploadSessionStore sessionStore) {
        this.wishlistApi = Objects.requireNonNull(wishlistApi, "wishlistApi");
        this.contributorLookup = Objects.requireNonNull(contributorLookup, "contributorLookup");
        this.videoRepository = Objects.requireNonNull(videoRepository, "videoRepository");
        this.sessionStore = Objects.requireNonNull(sessionStore, "sessionStore");
    }

    public String execute(int callerId, int wishItemId, int expectedSizeBytes) {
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
        String uploadId = UUID.randomUUID().toString();
        UploadSession session;
        try {
            session = new UploadSession(uploadId, wishItemId, callerId, expectedSizeBytes);
        } catch (IllegalArgumentException invalidSize) {
            throw new VideoException(VideoError.UPLOAD_INVALID, invalidSize.getMessage());
        }
        sessionStore.put(session);
        return uploadId;
    }
}
