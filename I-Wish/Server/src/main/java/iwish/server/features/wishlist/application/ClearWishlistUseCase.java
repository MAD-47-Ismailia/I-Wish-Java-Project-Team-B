package iwish.server.features.wishlist.application;

import iwish.server.features.wishlist.domain.WishItemRepository;
import java.util.Objects;

public final class ClearWishlistUseCase {
    private final WishItemRepository wishItemRepository;

    public ClearWishlistUseCase(WishItemRepository wishItemRepository) {
        this.wishItemRepository = Objects.requireNonNull(wishItemRepository, "wishItemRepository");
    }

    public int execute(int ownerId) {
        return wishItemRepository.clearWithoutContributions(ownerId);
    }
}
