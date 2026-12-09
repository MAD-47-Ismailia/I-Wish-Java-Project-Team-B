package iwish.server.features.video.domain;

import java.util.Optional;

public interface VideoRepository {
    boolean existsByWishItemId(int wishItemId);

    int insert(int wishItemId, int uploadedBy, String filePath, int sizeBytes);

    Optional<VideoRecord> findByWishItemId(int wishItemId);

    record VideoRecord(
            int videoId,
            int completionId,
            int wishItemId,
            int uploadedBy,
            String filePath,
            int sizeBytes) {}
}
