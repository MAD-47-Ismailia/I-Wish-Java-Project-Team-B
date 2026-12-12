package iwish.server.features.wishlist.application;

import iwish.server.core.db.TransactionRunner;
import iwish.server.features.wishlist.domain.CatalogRepository;
import iwish.server.features.wishlist.domain.CatalogRepository.ProductRow;
import iwish.server.features.wishlist.domain.WishItemRepository;
import iwish.server.features.wishlist.domain.WishlistError;
import iwish.server.features.wishlist.domain.WishlistException;
import java.util.Objects;

public final class AddWishItemUseCase {
    private static final int MIN_PRIORITY = 1;
    private static final int MAX_PRIORITY = 5;
    private static final int MAX_NOTE_LENGTH = 255;

    private final TransactionRunner transactionRunner;
    private final CatalogRepository catalogRepository;
    private final WishItemRepository wishItemRepository;

    public AddWishItemUseCase(CatalogRepository catalogRepository, WishItemRepository wishItemRepository) {
        this.transactionRunner = null;
        this.catalogRepository = Objects.requireNonNull(catalogRepository, "catalogRepository");
        this.wishItemRepository = Objects.requireNonNull(wishItemRepository, "wishItemRepository");
    }

    public AddWishItemUseCase(
            TransactionRunner transactionRunner,
            CatalogRepository catalogRepository,
            WishItemRepository wishItemRepository) {
        this.transactionRunner = Objects.requireNonNull(transactionRunner, "transactionRunner");
        this.catalogRepository = Objects.requireNonNull(catalogRepository, "catalogRepository");
        this.wishItemRepository = Objects.requireNonNull(wishItemRepository, "wishItemRepository");
    }

    public int execute(int ownerId, int productId, int priority, String note) {
        if (priority < MIN_PRIORITY || priority > MAX_PRIORITY) {
            throw new WishlistException(WishlistError.INVALID_INPUT, "Priority must be between 1 and 5.");
        }
        String normalizedNote = normalizeNote(note);
        return WishlistTransactions.run(transactionRunner, () -> {
            ProductRow product = catalogRepository.findActiveById(productId)
                    .orElseThrow(() -> new WishlistException(WishlistError.PRODUCT_NOT_FOUND));
            try {
                return wishItemRepository.insert(ownerId, productId, product.price(), priority, normalizedNote);
            } catch (IllegalStateException duplicate) {
                throw new WishlistException(WishlistError.DUPLICATE_WISH_ITEM);
            }
        });
    }

    private static String normalizeNote(String note) {
        if (note == null || note.isBlank()) {
            return null;
        }
        String trimmed = note.trim();
        if (trimmed.length() > MAX_NOTE_LENGTH) {
            throw new WishlistException(WishlistError.INVALID_INPUT, "Note cannot exceed 255 characters.");
        }
        return trimmed;
    }
}
