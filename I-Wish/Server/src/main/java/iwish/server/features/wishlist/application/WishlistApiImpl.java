package iwish.server.features.wishlist.application;

import iwish.server.features.wishlist.api.WishlistApi;
import iwish.server.features.wishlist.domain.WishItemRepository;
import iwish.server.features.wishlist.domain.WishItemRepository.FriendWishItemRow;
import iwish.server.features.wishlist.domain.WishItemStatus;
import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;

public final class WishlistApiImpl implements WishlistApi {
    private final WishItemRepository wishItemRepository;

    public WishlistApiImpl(WishItemRepository wishItemRepository) {
        this.wishItemRepository = Objects.requireNonNull(wishItemRepository, "wishItemRepository");
    }

    @Override
    public Optional<Integer> findOwnerId(int wishItemId) {
        return wishItemRepository.findOwnerId(wishItemId);
    }

    @Override
    public Optional<String> findItemName(int wishItemId) {
        return wishItemRepository.findById(wishItemId).map(FriendWishItemRow::productName);
    }

    @Override
    public Optional<WishItemStatus> findStatus(int wishItemId) {
        return wishItemRepository.findById(wishItemId).map(FriendWishItemRow::status);
    }

    @Override
    public FundingOutcome addToCollected(int wishItemId, BigDecimal amount) {
        Optional<FriendWishItemRow> existing = wishItemRepository.findById(wishItemId);
        if (existing.isEmpty()) {
            return FundingOutcome.NOT_OPEN;
        }
        FriendWishItemRow item = existing.get();
        if (item.status() != WishItemStatus.OPEN) {
            return FundingOutcome.NOT_OPEN;
        }
        BigDecimal remaining = item.targetPrice().subtract(item.collected());
        if (amount == null || amount.signum() <= 0 || amount.compareTo(remaining) > 0) {
            return FundingOutcome.EXCEEDS_REMAINING;
        }
        if (amount.compareTo(remaining) == 0) {
            return wishItemRepository.markFunded(wishItemId)
                    ? FundingOutcome.FULLY_FUNDED
                    : FundingOutcome.NOT_OPEN;
        }
        return FundingOutcome.ADDED;
    }

    @Override
    public boolean markBought(int wishItemId) {
        return wishItemRepository.markBought(wishItemId);
    }
}
