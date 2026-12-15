package iwish.common.video;

import java.io.Serializable;

public final class StartVideoRequest implements Serializable {
    private static final long serialVersionUID = 1L;

    private final int wishItemId;
    private final int expectedSizeBytes;
    private final boolean byCompletionId;

    public StartVideoRequest(int wishItemId, int expectedSizeBytes) {
        this(wishItemId, expectedSizeBytes, false);
    }

    private StartVideoRequest(int wishItemId, int expectedSizeBytes, boolean byCompletionId) {
        this.wishItemId = wishItemId;
        this.expectedSizeBytes = expectedSizeBytes;
        this.byCompletionId = byCompletionId;
    }

    public static StartVideoRequest forCompletion(int completionId, int expectedSizeBytes) {
        return new StartVideoRequest(completionId, expectedSizeBytes, true);
    }

    public int getWishItemId() {
        return wishItemId;
    }

    public int getExpectedSizeBytes() {
        return expectedSizeBytes;
    }

    public boolean isByCompletionId() {
        return byCompletionId;
    }
}
