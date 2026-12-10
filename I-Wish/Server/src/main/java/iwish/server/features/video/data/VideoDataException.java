package iwish.server.features.video.data;

public final class VideoDataException extends RuntimeException {
    private static final long serialVersionUID = 1L;
    public VideoDataException(String message, Throwable cause){
        super(message, cause);
    }
}