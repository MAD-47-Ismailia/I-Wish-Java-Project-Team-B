package iwish.server.features.chat.application;

import iwish.server.core.db.TransactionRunner;
import iwish.server.features.chat.domain.ChatError;
import iwish.server.features.chat.domain.ChatException;
import iwish.server.features.chat.domain.ChatRoomRecord;
import iwish.server.features.chat.domain.ChatRoomRepository;
import iwish.server.features.friends.api.FriendsApi;
import java.util.Optional;
import java.util.function.Supplier;

public class OpenDirectChatUseCase {
    private final TransactionRunner tx;
    private final ChatRoomRepository rooms;
    private final FriendsApi friends;

    public OpenDirectChatUseCase(TransactionRunner tx, ChatRoomRepository rooms, FriendsApi friends) {
        this.tx = tx;
        this.rooms = rooms;
        this.friends = friends;
    }

    public ChatRoomRecord open(int userId, int friendId) {
        if (userId == friendId) {
            throw new ChatException(ChatError.CANNOT_CHAT_WITH_SELF);
        }
        return tx.inTransaction(new OpenWork(userId, friendId));
    }

    /** Runs inside one transaction: finds the room of the two users, or creates it. */
    private class OpenWork implements Supplier<ChatRoomRecord> {
        private final int userId;
        private final int friendId;

        OpenWork(int userId, int friendId) {
            this.userId = userId;
            this.friendId = friendId;
        }

        @Override
        public ChatRoomRecord get() {
            if (!friends.areFriends(userId, friendId)) {
                throw new ChatException(ChatError.NOT_FRIENDS);
            }
            int low = Math.min(userId, friendId);
            int high = Math.max(userId, friendId);

            Optional<ChatRoomRecord> existing = rooms.findDirect(low, high);
            if (existing.isPresent()) {
                return existing.get();
            }
            int id = rooms.createDirect(low, high, userId);
            Optional<ChatRoomRecord> created = rooms.findById(id);
            if (created.isEmpty()) {
                throw new ChatException(ChatError.NOT_FOUND);
            }
            return created.get();
        }
    }
}
