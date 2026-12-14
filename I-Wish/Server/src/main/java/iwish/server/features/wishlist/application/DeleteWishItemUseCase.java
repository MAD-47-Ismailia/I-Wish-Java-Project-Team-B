package iwish.server.features.wishlist.application;

import iwish.server.core.db.TransactionRunner;
import iwish.server.features.contribution.api.RefundApi;
import iwish.server.features.wishlist.domain.WishItemRepository;
import iwish.server.features.wishlist.domain.WishItemRepository.FriendWishItemRow;
import iwish.server.features.wishlist.domain.WishItemStatus;
import iwish.server.features.wishlist.domain.WishlistError;
import iwish.server.features.wishlist.domain.WishlistException;
import java.util.Objects;

public final class DeleteWishItemUseCase {
    private final TransactionRunner transactionRunner;
    private final WishItemRepository wishItemRepository;
    private final RefundApi refunds;

    public DeleteWishItemUseCase(WishItemRepository wishItemRepository, RefundApi refunds) {
        this.transactionRunner = null;
        this.wishItemRepository = Objects.requireNonNull(wishItemRepository, "wishItemRepository");
        this.refunds = Objects.requireNonNull(refunds, "refunds");
    }

    public DeleteWishItemUseCase(TransactionRunner transactionRunner,
                                 WishItemRepository wishItemRepository,
                                 RefundApi refunds) {
        this.transactionRunner = Objects.requireNonNull(transactionRunner, "transactionRunner");
        this.wishItemRepository = Objects.requireNonNull(wishItemRepository, "wishItemRepository");
        this.refunds = Objects.requireNonNull(refunds, "refunds");
    }

    public void execute(int ownerId, int wishItemId) {
        WishlistTransactions.runVoid(transactionRunner, () -> {
            FriendWishItemRow item = wishItemRepository.findById(wishItemId)
                    .orElseThrow(() -> new WishlistException(WishlistError.WISH_ITEM_NOT_FOUND));
            if (item.ownerId() != ownerId) {
                throw new WishlistException(WishlistError.WISH_ITEM_NOT_FOUND);
            }
            if (item.status() == WishItemStatus.BOUGHT) {
                throw new WishlistException(WishlistError.ITEM_BOUGHT);
            }
            refunds.refundItem(wishItemId);
            if (!wishItemRepository.deleteActive(wishItemId, ownerId)) {
                throw new WishlistException(WishlistError.ITEM_BOUGHT);
            }
        });
    }
}
