package iwish.server.features.chat.application;

import iwish.common.chat.ChatRoomType;
import iwish.server.features.chat.domain.ChatError;
import iwish.server.features.chat.domain.ChatException;
import iwish.server.features.chat.domain.ChatRoomRecord;
import iwish.server.features.chat.domain.ChatRoomRepository;
import iwish.server.features.chat.domain.SecretChatAccessPolicy;
import iwish.server.features.friends.api.FriendsApi;
import iwish.server.features.wishlist.api.WishlistApi;
import java.util.Optional;

public class ChatAccessGuard {
    private final ChatRoomRepository rooms;
    private final FriendsApi friends;
    private final WishlistApi wishlist;
    private final SecretChatAccessPolicy policy = new SecretChatAccessPolicy();

    public ChatAccessGuard(ChatRoomRepository rooms, FriendsApi friends, WishlistApi wishlist) {
        this.rooms = rooms;
        this.friends = friends;
        this.wishlist = wishlist;
    }

    public ChatRoomRecord requireAccess(int userId, int roomId) {
        Optional<ChatRoomRecord> found = rooms.findById(roomId);
        if (found.isEmpty()) {
            throw new ChatException(ChatError.NOT_FOUND);
        }
        ChatRoomRecord room = found.get();
        if (!canAccess(userId, room)) {
            throw new ChatException(ChatError.NOT_FOUND);
        }
        return room;
    }

    public boolean canAccess(int userId, ChatRoomRecord room) {
        if (room.getType() == ChatRoomType.DIRECT) {
            int low = room.getUserLowId();
            int high = room.getUserHighId();
            if (userId != low && userId != high) {
                return false;
            }
            int other = (userId == low) ? high : low;
            return friends.areFriends(userId, other);
        }
        Optional<Integer> owner = wishlist.findOwnerId(room.getWishItemId());
        if (owner.isEmpty()) {
            return false; // the wish item was deleted
        }
        int ownerId = owner.get();
        return policy.canAccess(userId, ownerId, friends.areFriends(userId, ownerId))
                && rooms.isMember(room.getRoomId(), userId);
    }
}
