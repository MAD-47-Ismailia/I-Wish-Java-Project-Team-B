package iwish.common.video;

import java.io.Serializable;

public final class VideoChunkRequest implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String uploadId;
    private final int chunkIndex;
    private final byte[] data;

    public VideoChunkRequest(String uploadId, int chunkIndex, byte[] data) {
        this.uploadId = uploadId;
        this.chunkIndex = chunkIndex;
        this.data = data == null ? null : data.clone();
    }

    public String getUploadId() {
        return uploadId;
    }

    public int getChunkIndex() {
        return chunkIndex;
    }

    public byte[] getData() {
        return data == null ? null : data.clone();
    }
}
