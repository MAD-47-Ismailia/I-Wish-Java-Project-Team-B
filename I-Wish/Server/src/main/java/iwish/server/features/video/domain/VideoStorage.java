package iwish.server.features.video.domain;

import java.io.IOException;
import java.util.Arrays;

public interface VideoStorage {
    void appendTempChunk(String uploadId, byte[] data) throws IOException;

    String finalizeMp4(String uploadId, int expectedBytes) throws IOException;

    byte[] readVideo(String filePath) throws IOException;

    default byte[] readChunk(String filePath, long offset, int length) throws IOException {
        if (offset < 0 || length < 0) {
            throw new IllegalArgumentException("offset and length must be non-negative");
        }
        byte[] all = readVideo(filePath);
        if (offset >= all.length || length == 0) {
            return new byte[0];
        }
        int start = (int) offset;
        int end = (int) Math.min(all.length, offset + length);
        return Arrays.copyOfRange(all, start, end);
    }

    void deleteTemp(String uploadId) throws IOException;
}
