package iwish.server.features.wishlist.application;

import iwish.server.core.db.TransactionRunner;
import iwish.server.features.wishlist.domain.FriendshipChecker;
import iwish.server.features.wishlist.domain.WishItemRepository;
import iwish.server.features.wishlist.domain.WishItemRepository.FriendWishItemRow;
import iwish.server.features.wishlist.domain.WishlistError;
import iwish.server.features.wishlist.domain.WishlistException;
import java.util.List;
import java.util.Objects;

public final class ListFriendWishlistUseCase {
    private final TransactionRunner transactionRunner;
    private final FriendshipChecker friendshipChecker;
    private final WishItemRepository wishItemRepository;

    public ListFriendWishlistUseCase(FriendshipChecker friendshipChecker, WishItemRepository wishItemRepository) {
        this.transactionRunner = null;
        this.friendshipChecker = Objects.requireNonNull(friendshipChecker, "friendshipChecker");
        this.wishItemRepository = Objects.requireNonNull(wishItemRepository, "wishItemRepository");
    }

    public ListFriendWishlistUseCase(
            TransactionRunner transactionRunner,
            FriendshipChecker friendshipChecker,
            WishItemRepository wishItemRepository) {
        this.transactionRunner = Objects.requireNonNull(transactionRunner, "transactionRunner");
        this.friendshipChecker = Objects.requireNonNull(friendshipChecker, "friendshipChecker");
        this.wishItemRepository = Objects.requireNonNull(wishItemRepository, "wishItemRepository");
    }

    public List<FriendWishItemRow> execute(int callerId, int friendId) {
        if (callerId == friendId) {
            throw new WishlistException(WishlistError.NOT_FRIENDS);
        }
        return WishlistTransactions.run(transactionRunner, () -> {
            if (!friendshipChecker.areFriends(callerId, friendId)) {
                throw new WishlistException(WishlistError.NOT_FRIENDS);
            }
            return wishItemRepository.findByOwnerIdWithCollected(friendId);
        });
    }
}
