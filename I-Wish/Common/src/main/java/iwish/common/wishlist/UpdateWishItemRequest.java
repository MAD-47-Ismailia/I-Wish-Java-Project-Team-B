package iwish.common.wishlist;

import java.io.Serializable;


public final class UpdateWishItemRequest implements Serializable {
    private static final long serialVersionUID = 1L;

    private final int wishItemId;
    private final String note;

    public UpdateWishItemRequest(int wishItemId, String note) {
        this.wishItemId = wishItemId;
        this.note = note;
    }

    public int getWishItemId() { return wishItemId; }
    public String getNote() { return note; }
}
