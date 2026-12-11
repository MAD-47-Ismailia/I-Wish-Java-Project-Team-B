package iwish.common.wishlist;

import java.io.Serializable;
import java.math.BigDecimal;

/** Active catalog item returned by WISHLIST_LIST_CATALOG. */
public final class CatalogProduct implements Serializable {
    private static final long serialVersionUID = 1L;

    private final int productId;
    private final int categoryId;
    private final String categoryName;
    private final String name;
    private final String description;
    private final BigDecimal price;
    private final String imageUrl;

    public CatalogProduct(
            int productId,
            int categoryId,
            String categoryName,
            String name,
            String description,
            BigDecimal price,
            String imageUrl) {
        this.productId = productId;
        this.categoryId = categoryId;
        this.categoryName = categoryName;
        this.name = name;
        this.description = description;
        this.price = price;
        this.imageUrl = imageUrl;
    }

    public int getProductId() { return productId; }
    public int getCategoryId() { return categoryId; }
    public String getCategoryName() { return categoryName; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public BigDecimal getPrice() { return price; }
    public String getImageUrl() { return imageUrl; }
}
