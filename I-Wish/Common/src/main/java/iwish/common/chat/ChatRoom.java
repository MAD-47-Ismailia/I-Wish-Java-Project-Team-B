package iwish.common.chat;

import java.io.Serializable;

public final class ChatRoom implements Serializable {
    private static final long serialVersionUID = 1L;

    private final int roomId;
    private final ChatRoomType type;
    private final Integer otherUserId;
    private final Integer wishItemId;

    public ChatRoom(int roomId, ChatRoomType type, Integer otherUserId, Integer wishItemId) {
        this.roomId = roomId;
        this.type = type;
        this.otherUserId = otherUserId;
        this.wishItemId = wishItemId;
    }

    public int getRoomId() { return roomId; }
    public ChatRoomType getType() { return type; }
    public Integer getOtherUserId() { return otherUserId; }
    public Integer getWishItemId() { return wishItemId; }
}
