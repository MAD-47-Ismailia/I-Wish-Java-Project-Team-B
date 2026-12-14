package iwish.server.features.wishlist.application;

import iwish.server.core.db.TransactionRunner;
import iwish.server.features.wishlist.domain.WishItemRepository;
import iwish.server.features.wishlist.domain.WishlistError;
import iwish.server.features.wishlist.domain.WishlistException;
import java.util.Objects;

public final class UpdateWishItemUseCase {
    private final TransactionRunner transactionRunner;
    private final WishItemRepository wishItemRepository;

    public UpdateWishItemUseCase(WishItemRepository wishItemRepository) {
        this.transactionRunner = null;
        this.wishItemRepository = Objects.requireNonNull(wishItemRepository, "wishItemRepository");
    }

    public UpdateWishItemUseCase(TransactionRunner transactionRunner, WishItemRepository wishItemRepository) {
        this.transactionRunner = Objects.requireNonNull(transactionRunner, "transactionRunner");
        this.wishItemRepository = Objects.requireNonNull(wishItemRepository, "wishItemRepository");
    }

    public void execute(int ownerId, int wishItemId, String note) {
        execute(ownerId, wishItemId, null, note);
    }

    public void execute(int ownerId, int wishItemId, Integer priority, String note) {
        if (priority != null) {
            WishlistInputValidator.validatePriority(priority);
        }
        String normalizedNote = WishlistInputValidator.normalizeNote(note);
        WishlistTransactions.runVoid(transactionRunner, () -> {
            if (!wishItemRepository.updateItem(wishItemId, ownerId, priority, normalizedNote)) {
                throw new WishlistException(WishlistError.WISH_ITEM_NOT_FOUND);
            }
        });
    }
}
