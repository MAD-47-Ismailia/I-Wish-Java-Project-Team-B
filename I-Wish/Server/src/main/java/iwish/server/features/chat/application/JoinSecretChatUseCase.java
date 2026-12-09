package iwish.server.features.chat.application;

import iwish.server.features.chat.domain.*;
import iwish.server.features.friends.api.FriendsApi;
import iwish.server.features.wishlist.api.WishlistApi;

import java.util.Optional;

public class JoinSecretChatUseCase {
    private final ChatRoomRepository rooms;
    private final FriendsApi friends;
    private final WishlistApi wishlist;
    private final SecretChatAccessPolicy policy = new SecretChatAccessPolicy();

    public JoinSecretChatUseCase(ChatRoomRepository rooms, FriendsApi friends, WishlistApi wishlist) {
        this.rooms = rooms;
        this.friends = friends;
        this.wishlist = wishlist;
    }

    public ChatRoomRecord join(int userId, int wishItemId) {
        int ownerId = wishlist.findOwnerId(wishItemId);
        if (!policy.canAccess(userId, ownerId, friends.areFriends(userId, ownerId))) {
            throw new IllegalStateException("NOT_FOUND");
        }

        ChatRoomRecord room;
        Optional<ChatRoomRecord> existing = rooms.findSecretByWishItem(wishItemId);
        if (existing.isPresent()) {
            room = existing.get();
        } else {
            int id = rooms.createSecret(wishItemId, userId);
            Optional<ChatRoomRecord> created = rooms.findById(id);
            if (created.isEmpty()) {
                throw new IllegalStateException("NOT_FOUND");
            }
            room = created.get();
        }

        if (!rooms.isMember(room.getRoomId(), userId)) rooms.addMember(room.getRoomId(), userId);
        return room;
    }
}
