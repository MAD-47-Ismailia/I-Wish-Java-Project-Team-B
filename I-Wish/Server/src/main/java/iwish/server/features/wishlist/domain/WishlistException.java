package iwish.server.features.wishlist.domain;

public class WishlistException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    private final WishlistError error;

    public WishlistException(WishlistError error) {
        super(error.message());
        this.error = error;
    }

    public WishlistException(WishlistError error, String detail) {
        super(detail);
        this.error = error;
    }

    public WishlistError error() {
        return error;
    }
}
