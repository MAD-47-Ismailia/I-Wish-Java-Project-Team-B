package iwish.server.features.chat.application;

import iwish.server.features.chat.domain.*;
import iwish.server.features.friends.api.FriendsApi;

public class OpenDirectChatService {
    private final ChatRoomRepository rooms;
    private final FriendsApi friends;

    public OpenDirectChatService(ChatRoomRepository rooms, FriendsApi friends) {
        this.rooms = rooms;
        this.friends = friends;
    }

    public ChatRoomRecord open(int userId, int friendId) {
        if (userId == friendId) throw new IllegalArgumentException("Cannot chat with yourself");
        if (!friends.areFriends(userId, friendId)) throw new IllegalStateException("NOT_FRIENDS");
        int low = Math.min(userId, friendId), high = Math.max(userId, friendId);
        return rooms.findDirect(low, high).orElseGet(() -> {
            int id = rooms.createDirect(low, high, userId);
            return rooms.findById(id).orElseThrow();
        });
    }
}