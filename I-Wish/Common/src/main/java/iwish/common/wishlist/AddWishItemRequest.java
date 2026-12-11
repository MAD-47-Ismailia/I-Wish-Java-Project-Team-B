package iwish.common.wishlist;

import java.io.Serializable;

/** Payload of WISHLIST_ADD_ITEM. The response payload is the new wishItemId (Integer). */
public final class AddWishItemRequest implements Serializable {
    private static final long serialVersionUID = 1L;

    private final int productId;
    private final int priority;
    private final String note;

    public AddWishItemRequest(int productId, int priority, String note) {
        this.productId = productId;
        this.priority = priority;
        this.note = note;
    }

    public int getProductId() { return productId; }
    public int getPriority() { return priority; }
    public String getNote() { return note; }
}
