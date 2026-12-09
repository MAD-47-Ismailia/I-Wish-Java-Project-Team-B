package iwish.server.features.video.domain;

import java.io.IOException;

public interface VideoStorage {
    void appendTempChunk(String uploadId, byte[] data) throws IOException;

    String finalizeMp4(String uploadId, int expectedBytes) throws IOException;

    byte[] readVideo(String filePath) throws IOException;

    void deleteTemp(String uploadId) throws IOException;
}
