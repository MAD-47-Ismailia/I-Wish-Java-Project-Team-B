package iwish.server.features.chat.application;

import iwish.server.core.db.TransactionRunner;
import iwish.server.features.chat.domain.ChatError;
import iwish.server.features.chat.domain.ChatException;
import iwish.server.features.chat.domain.ChatRoomRecord;
import iwish.server.features.chat.domain.ChatRoomRepository;
import iwish.server.features.chat.domain.SecretChatAccessPolicy;
import iwish.server.features.friends.api.FriendsApi;
import iwish.server.features.wishlist.api.WishlistApi;
import java.util.Optional;
import java.util.function.Supplier;

public class JoinSecretChatUseCase {
    private final TransactionRunner tx;
    private final ChatRoomRepository rooms;
    private final FriendsApi friends;
    private final WishlistApi wishlist;
    private final SecretChatAccessPolicy policy = new SecretChatAccessPolicy();

    public JoinSecretChatUseCase(TransactionRunner tx, ChatRoomRepository rooms,
                                 FriendsApi friends, WishlistApi wishlist) {
        this.tx = tx;
        this.rooms = rooms;
        this.friends = friends;
        this.wishlist = wishlist;
    }

    public ChatRoomRecord join(int userId, int wishItemId) {
        return tx.inTransaction(new JoinWork(userId, wishItemId));
    }

    /** Runs inside one transaction: checks access, finds or creates the room, adds the user. */
    private class JoinWork implements Supplier<ChatRoomRecord> {
        private final int userId;
        private final int wishItemId;

        JoinWork(int userId, int wishItemId) {
            this.userId = userId;
            this.wishItemId = wishItemId;
        }

        @Override
        public ChatRoomRecord get() {
            Optional<Integer> owner = wishlist.findOwnerId(wishItemId);
            if (owner.isEmpty()) {
                throw new ChatException(ChatError.NOT_FOUND); // the wish item does not exist
            }
            int ownerId = owner.get();
            if (!policy.canAccess(userId, ownerId, friends.areFriends(userId, ownerId))) {
                throw new ChatException(ChatError.NOT_FOUND);
            }

            ChatRoomRecord room;
            Optional<ChatRoomRecord> existing = rooms.findSecretByWishItem(wishItemId);
            if (existing.isPresent()) {
                room = existing.get();
            } else {
                int id = rooms.createSecret(wishItemId, userId);
                Optional<ChatRoomRecord> created = rooms.findById(id);
                if (created.isEmpty()) {
                    throw new ChatException(ChatError.NOT_FOUND);
                }
                room = created.get();
            }

            if (!rooms.isMember(room.getRoomId(), userId)) {
                rooms.addMember(room.getRoomId(), userId);
            }
            return room;
        }
    }
}
