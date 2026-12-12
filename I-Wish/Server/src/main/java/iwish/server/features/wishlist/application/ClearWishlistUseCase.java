package iwish.server.features.wishlist.application;

import iwish.server.core.db.TransactionRunner;
import iwish.server.features.wishlist.domain.WishItemRepository;
import java.util.Objects;

public final class ClearWishlistUseCase {
    private final TransactionRunner transactionRunner;
    private final WishItemRepository wishItemRepository;

    public ClearWishlistUseCase(WishItemRepository wishItemRepository) {
        this.transactionRunner = null;
        this.wishItemRepository = Objects.requireNonNull(wishItemRepository, "wishItemRepository");
    }

    public ClearWishlistUseCase(TransactionRunner transactionRunner, WishItemRepository wishItemRepository) {
        this.transactionRunner = Objects.requireNonNull(transactionRunner, "transactionRunner");
        this.wishItemRepository = Objects.requireNonNull(wishItemRepository, "wishItemRepository");
    }

    public int execute(int ownerId) {
        return WishlistTransactions.run(transactionRunner, () -> wishItemRepository.clearWithoutContributions(ownerId));
    }
}
