package iwish.server.features.wishlist.application;

import iwish.server.features.wishlist.domain.FriendshipChecker;
import iwish.server.features.wishlist.domain.WishItemRepository;
import iwish.server.features.wishlist.domain.WishItemRepository.FriendWishItemRow;
import iwish.server.features.wishlist.domain.WishlistError;
import iwish.server.features.wishlist.domain.WishlistException;
import java.util.List;
import java.util.Objects;

public final class ListFriendWishlistUseCase {
    private final FriendshipChecker friendshipChecker;
    private final WishItemRepository wishItemRepository;

    public ListFriendWishlistUseCase(FriendshipChecker friendshipChecker, WishItemRepository wishItemRepository) {
        this.friendshipChecker = Objects.requireNonNull(friendshipChecker, "friendshipChecker");
        this.wishItemRepository = Objects.requireNonNull(wishItemRepository, "wishItemRepository");
    }

    public List<FriendWishItemRow> execute(int callerId, int friendId) {
        if (callerId == friendId || !friendshipChecker.areFriends(callerId, friendId)) {
            throw new WishlistException(WishlistError.NOT_FRIENDS);
        }
        return wishItemRepository.findByOwnerIdWithCollected(friendId);
    }
}
