package iwish.server.features.wishlist.application;

import iwish.server.core.db.TransactionRunner;
import iwish.server.features.wishlist.domain.CatalogRepository;
import iwish.server.features.wishlist.domain.CatalogRepository.ProductRow;
import iwish.server.features.wishlist.domain.WishItemRepository;
import iwish.server.features.wishlist.domain.WishlistError;
import iwish.server.features.wishlist.domain.WishlistException;
import java.util.Objects;

public final class AddWishItemUseCase {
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
        WishlistInputValidator.validatePriority(priority);
        String normalizedNote = WishlistInputValidator.normalizeNote(note);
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
}
