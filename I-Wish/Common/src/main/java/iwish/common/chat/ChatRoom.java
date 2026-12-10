package iwish.common.chat;

import java.io.Serializable;

/**
 * A chat room as the client sees it.
 * DIRECT: otherUserId is the friend, wishItemId is null.
 * GIFT_SECRET: wishItemId is the gift, otherUserId is null.
 */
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
