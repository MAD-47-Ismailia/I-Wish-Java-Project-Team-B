package iwish.common.wishlist;

import java.io.Serializable;


public final class UpdateWishItemRequest implements Serializable {
    private static final long serialVersionUID = 1L;

    private final int wishItemId;
    private final Integer priority;
    private final String note;

    public UpdateWishItemRequest(int wishItemId, String note) {
        this(wishItemId, null, note);
    }

    public UpdateWishItemRequest(int wishItemId, Integer priority, String note) {
        this.wishItemId = wishItemId;
        this.priority = priority;
        this.note = note;
    }

    public int getWishItemId() { return wishItemId; }
    public Integer getPriority() { return priority; }
    public String getNote() { return note; }
}
