package iwish.server.features.chat.application;

import iwish.server.features.chat.domain.*;
import iwish.server.features.friends.api.FriendsApi;
import iwish.server.features.wishlist.api.WishlistApi;

public class JoinSecretChatService {
    private final ChatRoomRepository rooms;
    private final FriendsApi friends;
    private final WishlistApi wishlist;
    private final SecretChatAccessPolicy policy = new SecretChatAccessPolicy();

    public JoinSecretChatService(ChatRoomRepository rooms, FriendsApi friends, WishlistApi wishlist) {
        this.rooms = rooms;
        this.friends = friends;
        this.wishlist = wishlist;
    }

    public ChatRoomRecord join(int userId, int wishItemId) {
        int ownerId = wishlist.findOwnerId(wishItemId);
        if (!policy.canAccess(userId, ownerId, friends.areFriends(userId, ownerId))) {
            throw new IllegalStateException("NOT_FOUND");
        }
        ChatRoomRecord room = rooms.findSecretByWishItem(wishItemId).orElseGet(() -> {
            int id = rooms.createSecret(wishItemId, userId);
            return rooms.findById(id).orElseThrow();
        });
        if (!rooms.isMember(room.getRoomId(), userId)) rooms.addMember(room.getRoomId(), userId);
        return room;
    }
}