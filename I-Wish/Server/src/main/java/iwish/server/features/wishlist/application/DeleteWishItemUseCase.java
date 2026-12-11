package iwish.server.features.wishlist.application;

import iwish.server.core.db.TransactionRunner;
import iwish.server.features.wishlist.domain.WishItemRepository;
import iwish.server.features.wishlist.domain.WishlistError;
import iwish.server.features.wishlist.domain.WishlistException;
import java.util.Objects;

public final class DeleteWishItemUseCase {
    private final TransactionRunner transactionRunner;
    private final WishItemRepository wishItemRepository;

    public DeleteWishItemUseCase(WishItemRepository wishItemRepository) {
        this.transactionRunner = null;
        this.wishItemRepository = Objects.requireNonNull(wishItemRepository, "wishItemRepository");
    }

    public DeleteWishItemUseCase(TransactionRunner transactionRunner, WishItemRepository wishItemRepository) {
        this.transactionRunner = Objects.requireNonNull(transactionRunner, "transactionRunner");
        this.wishItemRepository = Objects.requireNonNull(wishItemRepository, "wishItemRepository");
    }

    public void execute(int ownerId, int wishItemId) {
        WishlistTransactions.runVoid(transactionRunner, () -> {
            int actualOwnerId = wishItemRepository.findOwnerId(wishItemId)
                    .orElseThrow(() -> new WishlistException(WishlistError.WISH_ITEM_NOT_FOUND));
            if (actualOwnerId != ownerId) {
                throw new WishlistException(WishlistError.WISH_ITEM_NOT_FOUND);
            }
            if (wishItemRepository.hasContributions(wishItemId)) {
                throw new WishlistException(WishlistError.HAS_CONTRIBUTIONS);
            }
            if (!wishItemRepository.deleteIfNoContributions(wishItemId, ownerId)) {
                throw new WishlistException(WishlistError.HAS_CONTRIBUTIONS);
            }
        });
    }
}
