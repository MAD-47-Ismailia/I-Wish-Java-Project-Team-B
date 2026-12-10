package iwish.server.features.video.domain;

public class VideoException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    private final VideoError error;

    public VideoException(VideoError error) {
        super(error.message());
        this.error = error;
    }

    public VideoException(VideoError error, String detail) {
        super(detail);
        this.error = error;
    }

    public VideoError error() {
        return error;
    }
}
