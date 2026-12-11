package iwish.common.video;

import java.io.Serializable;

public final class DownloadVideoRequest implements Serializable {
    private static final long serialVersionUID = 1L;

    private final int wishItemId;
    private final int chunkIndex;

    public DownloadVideoRequest(int wishItemId) {
        this(wishItemId, 0);
    }

    public DownloadVideoRequest(int wishItemId, int chunkIndex) {
        this.wishItemId = wishItemId;
        this.chunkIndex = chunkIndex;
    }

    public int getWishItemId() {
        return wishItemId;
    }

    public int getChunkIndex() {
        return chunkIndex;
    }
}
