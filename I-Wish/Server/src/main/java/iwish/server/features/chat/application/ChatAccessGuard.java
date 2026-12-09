package iwish.server.features.chat.application;

import iwish.common.chat.ChatRoomType;
import iwish.server.features.chat.domain.*;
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
            throw new IllegalStateException("NOT_FOUND");
        }
        ChatRoomRecord room = found.get();
        if (!canAccess(userId, room)) {
            throw new IllegalStateException("NOT_FOUND");
        }
        return room;
    }

    public boolean canAccess(int userId, ChatRoomRecord room) {
        if (room.getType() == ChatRoomType.DIRECT) {
            int low = room.getUserLowId(), high = room.getUserHighId();
            if (userId != low && userId != high) return false;
            int other = (userId == low) ? high : low;
            return friends.areFriends(userId, other);
        }
        int ownerId = wishlist.findOwnerId(room.getWishItemId());
        return policy.canAccess(userId, ownerId, friends.areFriends(userId, ownerId))
                && rooms.isMember(room.getRoomId(), userId);
    }
}
