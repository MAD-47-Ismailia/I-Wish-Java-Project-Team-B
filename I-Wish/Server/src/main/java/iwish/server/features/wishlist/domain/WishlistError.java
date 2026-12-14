package iwish.server.features.wishlist.domain;

public enum WishlistError {
    PRODUCT_NOT_FOUND("Catalog product was not found."),
    WISH_ITEM_NOT_FOUND("Wish item was not found."),
    DUPLICATE_WISH_ITEM("This product is already in your active wish list."),
    HAS_CONTRIBUTIONS("Cannot delete a wish item that already has contributions."),
    ITEM_BOUGHT("A bought wish item cannot be deleted."),
    NOT_FRIENDS("Only friends can view this wish list."),
    INVALID_INPUT("Invalid wishlist or catalog input.");

    private final String message;

    WishlistError(String message) {
        this.message = message;
    }

    public String message() {
        return message;
    }
}
