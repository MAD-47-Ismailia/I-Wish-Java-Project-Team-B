package iwish.server.features.wishlist.api;

import iwish.server.features.wishlist.domain.WishItemStatus;
import java.math.BigDecimal;
import java.util.Optional;

public interface WishlistApi {
    Optional<Integer> findOwnerId(int wishItemId);

    Optional<String> findItemName(int wishItemId);

    Optional<WishItemStatus> findStatus(int wishItemId);

    FundingOutcome addToCollected(int wishItemId, BigDecimal amount);

    boolean markBought(int wishItemId);

    enum FundingOutcome {
        ADDED,
        FULLY_FUNDED,
        NOT_OPEN,
        EXCEEDS_REMAINING
    }
}
