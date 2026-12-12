package iwish.server.features.wishlist.application;

import iwish.server.core.db.TransactionRunner;
import iwish.server.features.wishlist.domain.WishItemRepository;
import iwish.server.features.wishlist.domain.WishlistError;
import iwish.server.features.wishlist.domain.WishlistException;
import java.util.Objects;

public final class UpdateWishItemUseCase {
    private static final int MAX_NOTE_LENGTH = 255;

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
        String normalizedNote = normalizeNote(note);
        WishlistTransactions.runVoid(transactionRunner, () -> {
            if (!wishItemRepository.updateNote(wishItemId, ownerId, normalizedNote)) {
                throw new WishlistException(WishlistError.WISH_ITEM_NOT_FOUND);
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
