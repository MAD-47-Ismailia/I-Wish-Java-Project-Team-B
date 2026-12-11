package iwish.server.features.video.domain;

public enum VideoError {
    ITEM_NOT_FOUND("Wish item was not found."),
    ITEM_NOT_FUNDED("Video upload is only allowed when the wish item is FUNDED."),
    VIDEO_ALREADY_SENT("A gift video has already been uploaded for this wish item."),
    VIDEO_NOT_FOUND("No gift video was found for this wish item."),
    NOT_ALLOWED("You are not allowed to access this gift video."),
    UPLOAD_NOT_FOUND("Upload session was not found."),
    VIDEO_TOO_LARGE("Video size must not exceed 20 MB."),
    UPLOAD_INVALID("Invalid MP4 video upload."),
    INVALID_CHUNK("Invalid or out-of-order video chunk.");

    private final String message;

    VideoError(String message) {
        this.message = message;
    }

    public String message() {
        return message;
    }
}
