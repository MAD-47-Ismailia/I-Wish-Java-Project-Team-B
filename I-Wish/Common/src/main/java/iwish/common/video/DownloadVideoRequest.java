package iwish.common.video;

import java.io.Serializable;

public final class DownloadVideoRequest implements Serializable {
    private static final long serialVersionUID = 1L;

    private final int wishItemId;
    private final int chunkIndex;
    private final boolean byCompletionId;

    public DownloadVideoRequest(int wishItemId) {
        this(wishItemId, 0, false);
    }

    public DownloadVideoRequest(int wishItemId, int chunkIndex) {
        this(wishItemId, chunkIndex, false);
    }

    private DownloadVideoRequest(int wishItemId, int chunkIndex, boolean byCompletionId) {
        this.wishItemId = wishItemId;
        this.chunkIndex = chunkIndex;
        this.byCompletionId = byCompletionId;
    }

    public static DownloadVideoRequest forCompletion(int completionId, int chunkIndex) {
        return new DownloadVideoRequest(completionId, chunkIndex, true);
    }

    public int getWishItemId() {
        return wishItemId;
    }

    public int getChunkIndex() {
        return chunkIndex;
    }

    public boolean isByCompletionId() {
        return byCompletionId;
    }
}
