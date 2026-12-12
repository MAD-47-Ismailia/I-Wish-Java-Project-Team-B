package iwish.server.features.wishlist.application;

import iwish.server.core.db.TransactionRunner;
import iwish.server.features.wishlist.domain.WishItemRepository;
import iwish.server.features.wishlist.domain.WishItemRepository.MyWishItemRow;
import java.util.List;
import java.util.Objects;

public final class ListMyWishlistUseCase {
    private final TransactionRunner transactionRunner;
    private final WishItemRepository wishItemRepository;

    public ListMyWishlistUseCase(WishItemRepository wishItemRepository) {
        this.transactionRunner = null;
        this.wishItemRepository = Objects.requireNonNull(wishItemRepository, "wishItemRepository");
    }

    public ListMyWishlistUseCase(TransactionRunner transactionRunner, WishItemRepository wishItemRepository) {
        this.transactionRunner = Objects.requireNonNull(transactionRunner, "transactionRunner");
        this.wishItemRepository = Objects.requireNonNull(wishItemRepository, "wishItemRepository");
    }

    public List<MyWishItemRow> execute(int ownerId) {
        return WishlistTransactions.run(transactionRunner, () -> wishItemRepository.findByOwnerId(ownerId));
    }
}
