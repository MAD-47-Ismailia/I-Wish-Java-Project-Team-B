package iwish.common.video;

import java.io.Serializable;

public final class StartVideoRequest implements Serializable {
    private static final long serialVersionUID = 1L;

    private final int wishItemId;
    private final int expectedSizeBytes;

    public StartVideoRequest(int wishItemId, int expectedSizeBytes) {
        this.wishItemId = wishItemId;
        this.expectedSizeBytes = expectedSizeBytes;
    }

    public int getWishItemId() {
        return wishItemId;
    }

    public int getExpectedSizeBytes() {
        return expectedSizeBytes;
    }
}
