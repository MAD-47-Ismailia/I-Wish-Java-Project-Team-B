package iwish.server.features.wishlist.domain;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface WishItemRepository {
    List<MyWishItemRow> findByOwnerId(int ownerId);

    List<FriendWishItemRow> findByOwnerIdWithCollected(int ownerId);

    Optional<FriendWishItemRow> findById(int wishItemId);

    Optional<Integer> findOwnerId(int wishItemId);

    int insert(int ownerId, int productId, BigDecimal targetPrice, int priority, String note);

    boolean updateNote(int wishItemId, int ownerId, String note);

    boolean updateItem(int wishItemId, int ownerId, Integer priority, String note);

    boolean hasContributions(int wishItemId);

    boolean deleteIfNoContributions(int wishItemId, int ownerId);

    int clearWithoutContributions(int ownerId);

    boolean deleteActive(int wishItemId, int ownerId);

    boolean markFunded(int wishItemId);

    boolean markBought(int wishItemId);

    record MyWishItemRow(
            int wishItemId,
            int ownerId,
            int productId,
            String productName,
            BigDecimal targetPrice,
            int priority,
            String note,
            WishItemStatus status) {}

    record FriendWishItemRow(
            int wishItemId,
            int ownerId,
            int productId,
            String productName,
            BigDecimal targetPrice,
            BigDecimal collected,
            int priority,
            String note,
            WishItemStatus status) {}
}
