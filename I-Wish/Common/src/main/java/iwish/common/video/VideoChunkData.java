package iwish.common.video;

import java.io.Serializable;

public final class VideoChunkData implements Serializable {
    private static final long serialVersionUID = 1L;

    private final int videoId;
    private final int totalSizeBytes;
    private final int chunkIndex;
    private final int totalChunks;
    private final byte[] data;

    public VideoChunkData(int videoId, int totalSizeBytes, int chunkIndex, int totalChunks, byte[] data) {
        this.videoId = videoId;
        this.totalSizeBytes = totalSizeBytes;
        this.chunkIndex = chunkIndex;
        this.totalChunks = totalChunks;
        this.data = data == null ? null : data.clone();
    }

    public int getVideoId() {
        return videoId;
    }

    public int getTotalSizeBytes() {
        return totalSizeBytes;
    }

    public int getChunkIndex() {
        return chunkIndex;
    }

    public int getTotalChunks() {
        return totalChunks;
    }

    public byte[] getData() {
        return data == null ? null : data.clone();
    }
}
