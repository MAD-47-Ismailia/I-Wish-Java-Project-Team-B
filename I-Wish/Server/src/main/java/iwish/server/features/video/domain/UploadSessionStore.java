package iwish.server.features.video.domain;

import java.util.Optional;

public interface UploadSessionStore {
    void put(UploadSession session);

    Optional<UploadSession> find(String uploadId);

    Optional<UploadSession> remove(String uploadId);
}
