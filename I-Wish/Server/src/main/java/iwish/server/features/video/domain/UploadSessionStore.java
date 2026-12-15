package iwish.server.features.video.domain;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface UploadSessionStore {
    void put(UploadSession session);

    Optional<UploadSession> putReplacingUserItem(UploadSession session);

    Optional<UploadSession> find(String uploadId);

    Optional<UploadSession> remove(String uploadId);

    List<UploadSession> purgeExpired();

    default Instant currentInstant() {
        return Instant.now();
    }

    default int activeCount() {
        return 0;
    }
}
