package iwish.server.features.wishlist.data;

public class WishlistDataException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public WishlistDataException(String message, Throwable cause) {
        super(message, cause);
    }
}