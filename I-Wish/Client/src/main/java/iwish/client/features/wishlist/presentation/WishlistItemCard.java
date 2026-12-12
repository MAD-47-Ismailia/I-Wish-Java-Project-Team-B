package iwish.client.features.wishlist.presentation;

import java.math.BigDecimal;
import java.util.List;

// TODO(server): replace client sample models with Common WishItem / CatalogItem responses.
public record WishlistItemCard(
        int id,
        String name,
        String category,
        BigDecimal price,
        String note,
        String status,
        boolean inWishlist) {

    public static List<WishlistItemCard> myWishlistSample() {
        return List.of(
                new WishlistItemCard(1, "Wireless Headphones", "Electronics", new BigDecimal("3200.00"), "Birthday wish!", "OPEN", true),
                new WishlistItemCard(2, "Coffee Maker", "Home", new BigDecimal("2600.00"), "For the kitchen counter", "BOUGHT", true),
                new WishlistItemCard(3, "Clean Code", "Books", new BigDecimal("700.00"), "Paperback edition", "OPEN", true),
                new WishlistItemCard(4, "Power Bank 20000mAh", "Electronics", new BigDecimal("950.00"), "Travel backup", "FUNDED", true));
    }

    public static List<WishlistItemCard> catalogSample() {
        return List.of(
                new WishlistItemCard(10, "Wireless Headphones", "Electronics", new BigDecimal("3200.00"), "Over-ear, noise cancelling", "ACTIVE", false),
                new WishlistItemCard(11, "Smart Watch", "Electronics", new BigDecimal("4500.00"), "Fitness and notifications", "ACTIVE", false),
                new WishlistItemCard(12, "Mechanical Keyboard", "Electronics", new BigDecimal("2400.00"), "Tactile switches", "ACTIVE", false),
                new WishlistItemCard(13, "Running Shoes", "Sports", new BigDecimal("2900.00"), "Lightweight road trainers", "ACTIVE", false),
                new WishlistItemCard(14, "Coffee Maker", "Home", new BigDecimal("2600.00"), "Drip, 1.2 L glass carafe", "ACTIVE", false),
                new WishlistItemCard(15, "LEGO City Set", "Toys", new BigDecimal("1900.00"), "Building blocks set", "ACTIVE", false));
    }
}
