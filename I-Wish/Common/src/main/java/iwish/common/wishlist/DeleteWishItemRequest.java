package iwish.common.wishlist;

import java.io.Serializable;

/** Payload of WISHLIST_DELETE_ITEM. */
public final class DeleteWishItemRequest implements Serializable {
    private static final long serialVersionUID = 1L;

    private final int wishItemId;

    public DeleteWishItemRequest(int wishItemId) {
        this.wishItemId = wishItemId;
    }

    public int getWishItemId() { return wishItemId; }
}
