package iwish.server.features.video.data;

import iwish.server.features.video.domain.UploadSession;
import iwish.server.features.video.domain.UploadSessionStore;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public final class InMemoryUploadSessionStore implements UploadSessionStore {
    private final ConcurrentHashMap<String, UploadSession> sessions = new ConcurrentHashMap<>();

    @Override
    public void put(UploadSession session) {
        Objects.requireNonNull(session, "session");
        sessions.put(session.getUploadId(), session);
    }

    @Override
    public Optional<UploadSession> find(String uploadId) {
        if (uploadId == null || uploadId.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(sessions.get(uploadId));
    }

    @Override
    public Optional<UploadSession> remove(String uploadId) {
        if (uploadId == null || uploadId.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(sessions.remove(uploadId));
    }
}
