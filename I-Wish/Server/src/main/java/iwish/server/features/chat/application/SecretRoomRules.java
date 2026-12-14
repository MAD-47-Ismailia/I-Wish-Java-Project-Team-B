package iwish.server.features.chat.application;

import iwish.common.chat.ChatRoomType;
import iwish.server.features.chat.domain.ChatRoomRecord;
import iwish.server.features.wishlist.api.WishlistApi;
import iwish.server.features.wishlist.domain.WishItemStatus;
import java.util.Optional;

/** A secret gift chat becomes read-only once its wish item is BOUGHT. Direct chats never do. */
final class SecretRoomRules {
    private SecretRoomRules() {
    }

    static boolean isReadOnly(WishlistApi wishlist, ChatRoomRecord room) {
        if (room.getType() != ChatRoomType.GIFT_SECRET || room.getWishItemId() == null) {
            return false;
        }
        Optional<WishItemStatus> status = wishlist.findStatus(room.getWishItemId());
        return status.isPresent() && status.get() == WishItemStatus.BOUGHT;
    }
}
