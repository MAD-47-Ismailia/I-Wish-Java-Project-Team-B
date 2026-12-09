package iwish.server.features.video.application;

import iwish.server.features.video.data.VideoDataException;
import iwish.server.features.video.domain.ContributorLookup;
import iwish.server.features.video.domain.VideoError;
import iwish.server.features.video.domain.VideoException;
import iwish.server.features.video.domain.VideoRepository;
import iwish.server.features.video.domain.VideoRepository.VideoRecord;
import iwish.server.features.video.domain.VideoStorage;
import iwish.server.features.wishlist.api.WishlistApi;
import java.io.IOException;
import java.util.Objects;

public final class DownloadVideoUseCase {
    private final VideoRepository videoRepository;
    private final WishlistApi wishlistApi;
    private final ContributorLookup contributorLookup;
    private final VideoStorage videoStorage;

    public DownloadVideoUseCase(VideoRepository videoRepository,
                                WishlistApi wishlistApi,
                                ContributorLookup contributorLookup,
                                VideoStorage videoStorage) {
        this.videoRepository = Objects.requireNonNull(videoRepository, "videoRepository");
        this.wishlistApi = Objects.requireNonNull(wishlistApi, "wishlistApi");
        this.contributorLookup = Objects.requireNonNull(contributorLookup, "contributorLookup");
        this.videoStorage = Objects.requireNonNull(videoStorage, "videoStorage");
    }

    public DownloadedVideo execute(int callerId, int wishItemId) {
        VideoRecord video = videoRepository.findByWishItemId(wishItemId)
                .orElseThrow(() -> new VideoException(VideoError.VIDEO_NOT_FOUND));
        int ownerId = wishlistApi.findOwnerId(wishItemId)
                .orElseThrow(() -> new VideoException(VideoError.ITEM_NOT_FOUND));
        if (callerId != ownerId && !contributorLookup.isContributor(wishItemId, callerId)) {
            throw new VideoException(VideoError.NOT_ALLOWED, "Only the owner or contributors can download this video.");
        }
        try {
            byte[] content = videoStorage.readVideo(video.filePath());
            return new DownloadedVideo(video.videoId(), video.sizeBytes(), content);
        } catch (IOException e) {
            throw new VideoDataException("Could not read gift video file for wish item " + wishItemId, e);
        }
    }

    public record DownloadedVideo(int videoId, int sizeBytes, byte[] content) {}
}
