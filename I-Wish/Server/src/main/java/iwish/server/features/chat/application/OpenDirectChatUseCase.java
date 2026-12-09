package iwish.server.features.chat.application;

import iwish.server.features.chat.domain.*;
import iwish.server.features.friends.api.FriendsApi;

import java.util.Optional;

public class OpenDirectChatUseCase {
    private final ChatRoomRepository rooms;
    private final FriendsApi friends;

    public OpenDirectChatUseCase(ChatRoomRepository rooms, FriendsApi friends) {
        this.rooms = rooms;
        this.friends = friends;
    }

    public ChatRoomRecord open(int userId, int friendId) {
        if (userId == friendId) throw new IllegalArgumentException("Cannot chat with yourself");
        if (!friends.areFriends(userId, friendId)) throw new IllegalStateException("NOT_FRIENDS");
        int low = Math.min(userId, friendId), high = Math.max(userId, friendId);

        Optional<ChatRoomRecord> existing = rooms.findDirect(low, high);
        if (existing.isPresent()) {
            return existing.get();
        }
        int id = rooms.createDirect(low, high, userId);
        Optional<ChatRoomRecord> created = rooms.findById(id);
        if (created.isEmpty()) {
            throw new IllegalStateException("NOT_FOUND");
        }
        return created.get();
    }
}
