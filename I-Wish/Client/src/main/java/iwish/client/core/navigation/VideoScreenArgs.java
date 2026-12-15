package iwish.client.core.navigation;

import java.util.Objects;

public final class VideoScreenArgs {

    private final int targetId;
    private final boolean byCompletionId;
    private final String title;

    private VideoScreenArgs(int targetId, boolean byCompletionId, String title) {
        this.targetId = targetId;
        this.byCompletionId = byCompletionId;
        this.title = title == null ? "" : title;
    }

    public static VideoScreenArgs forWishItem(int wishItemId, String title) {
        return new VideoScreenArgs(wishItemId, false, title);
    }

    public static VideoScreenArgs forCompletion(int completionId, String title) {
        return new VideoScreenArgs(completionId, true, title);
    }

    public int getTargetId() {
        return targetId;
    }

    public boolean isByCompletionId() {
        return byCompletionId;
    }

    public String getTitle() {
        return title;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof VideoScreenArgs other)) {
            return false;
        }
        return targetId == other.targetId
                && byCompletionId == other.byCompletionId
                && Objects.equals(title, other.title);
    }

    @Override
    public int hashCode() {
        return Objects.hash(targetId, byCompletionId, title);
    }
}
