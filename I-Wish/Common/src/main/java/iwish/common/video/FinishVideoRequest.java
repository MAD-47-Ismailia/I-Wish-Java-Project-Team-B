package iwish.common.video;

import java.io.Serializable;

public final class FinishVideoRequest implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String uploadId;

    public FinishVideoRequest(String uploadId) {
        this.uploadId = uploadId;
    }

    public String getUploadId() {
        return uploadId;
    }
}
