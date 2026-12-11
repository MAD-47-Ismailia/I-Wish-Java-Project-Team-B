package iwish.common.wishlist;

import java.io.Serializable;
import java.math.BigDecimal;

/** Friend's wish item returned by WISHLIST_LIST_FRIEND (includes collected progress). */
public final class FriendWishItem implements Serializable {
    private static final long serialVersionUID = 1L;

    private final int wishItemId;
    private final int ownerId;
    private final int productId;
    private final String productName;
    private final BigDecimal targetPrice;
    private final BigDecimal collected;
    private final int priority;
    private final String note;
    private final String status;

    public FriendWishItem(
            int wishItemId,
            int ownerId,
            int productId,
            String productName,
            BigDecimal targetPrice,
            BigDecimal collected,
            int priority,
            String note,
            String status) {
        this.wishItemId = wishItemId;
        this.ownerId = ownerId;
        this.productId = productId;
        this.productName = productName;
        this.targetPrice = targetPrice;
        this.collected = collected;
        this.priority = priority;
        this.note = note;
        this.status = status;
    }

    public int getWishItemId() { return wishItemId; }
    public int getOwnerId() { return ownerId; }
    public int getProductId() { return productId; }
    public String getProductName() { return productName; }
    public BigDecimal getTargetPrice() { return targetPrice; }
    public BigDecimal getCollected() { return collected; }
    public int getPriority() { return priority; }
    public String getNote() { return note; }
    public String getStatus() { return status; }
}
