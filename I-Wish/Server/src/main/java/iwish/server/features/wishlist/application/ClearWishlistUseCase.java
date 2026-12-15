package iwish.server.features.wishlist.application;

import iwish.server.core.db.TransactionRunner;
import iwish.server.features.contribution.api.RefundApi;
import iwish.server.features.wishlist.domain.WishItemRepository;
import iwish.server.features.wishlist.domain.WishItemRepository.MyWishItemRow;
import iwish.server.features.wishlist.domain.WishItemStatus;
import java.util.Objects;

public final class ClearWishlistUseCase {
    private final TransactionRunner transactionRunner;
    private final WishItemRepository wishItemRepository;
    private final RefundApi refunds;

    public ClearWishlistUseCase(WishItemRepository wishItemRepository, RefundApi refunds) {
        this.transactionRunner = null;
        this.wishItemRepository = Objects.requireNonNull(wishItemRepository, "wishItemRepository");
        this.refunds = Objects.requireNonNull(refunds, "refunds");
    }

    public ClearWishlistUseCase(TransactionRunner transactionRunner,
                                WishItemRepository wishItemRepository,
                                RefundApi refunds) {
        this.transactionRunner = Objects.requireNonNull(transactionRunner, "transactionRunner");
        this.wishItemRepository = Objects.requireNonNull(wishItemRepository, "wishItemRepository");
        this.refunds = Objects.requireNonNull(refunds, "refunds");
    }

    public int execute(int ownerId) {
        return WishlistTransactions.run(transactionRunner, () -> {
            int removed = 0;
            for (MyWishItemRow item : wishItemRepository.findByOwnerId(ownerId)) {
                if (item.status() == WishItemStatus.BOUGHT) {
                    continue;
                }
                refunds.refundItem(item.wishItemId());
                if (wishItemRepository.deleteActive(item.wishItemId(), ownerId)) {
                    removed++;
                }
            }
            return removed;
        });
    }
}
