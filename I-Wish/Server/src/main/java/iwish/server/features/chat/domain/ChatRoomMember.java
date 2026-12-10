package iwish.server.features.chat.domain;

import java.time.Instant;

public final class ChatRoomMember {
    private final int roomId;
    private final int userId;
    private final Instant joinedAt;

    public ChatRoomMember(int roomId, int userId, Instant joinedAt) {
        this.roomId = roomId;
        this.userId = userId;
        this.joinedAt = joinedAt;
    }

    public int getRoomId() { return roomId; }
    public int getUserId() { return userId; }
    public Instant getJoinedAt() { return joinedAt; }
}