package iwish.server.features.chat.domain;

import iwish.common.chat.ChatRoomType;

public final class ChatRoomRecord {
    private final int roomId;
    private final ChatRoomType type;
    private final Integer userLowId;   
    private final Integer userHighId;  
    private final Integer wishItemId;  

    public ChatRoomRecord(int roomId, ChatRoomType type,
                          Integer userLowId, Integer userHighId, Integer wishItemId) {
        this.roomId = roomId;
        this.type = type;
        this.userLowId = userLowId;
        this.userHighId = userHighId;
        this.wishItemId = wishItemId;
    }

    public int getRoomId() { return roomId; }
    public ChatRoomType getType() { return type; }
    public Integer getUserLowId() { return userLowId; }
    public Integer getUserHighId() { return userHighId; }
    public Integer getWishItemId() { return wishItemId; }
}