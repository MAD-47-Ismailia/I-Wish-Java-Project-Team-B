package iwish.common.wishlist;

import java.io.Serializable;
import java.math.BigDecimal;

/** Owner's wish item returned by WISHLIST_LIST_MINE (omits collected amount). */
public final class MyWishItem implements Serializable {
    private static final long serialVersionUID = 1L;

    private final int wishItemId;
    private final int productId;
    private final String productName;
    private final BigDecimal targetPrice;
    private final int priority;
    private final String note;
    private final String status;

    public MyWishItem(
            int wishItemId,
            int productId,
            String productName,
            BigDecimal targetPrice,
            int priority,
            String note,
            String status) {
        this.wishItemId = wishItemId;
        this.productId = productId;
        this.productName = productName;
        this.targetPrice = targetPrice;
        this.priority = priority;
        this.note = note;
        this.status = status;
    }

    public int getWishItemId() { return wishItemId; }
    public int getProductId() { return productId; }
    public String getProductName() { return productName; }
    public BigDecimal getTargetPrice() { return targetPrice; }
    public int getPriority() { return priority; }
    public String getNote() { return note; }
    public String getStatus() { return status; }
}
