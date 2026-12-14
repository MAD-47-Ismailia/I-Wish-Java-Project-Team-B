package iwish.common.chat;

import java.io.Serializable;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public final class ChatRoom implements Serializable {
    private static final long serialVersionUID = 3L;

    private final int roomId;
    private final ChatRoomType type;
    private final Integer otherUserId;
    private final Integer wishItemId;
    private final LinkedHashMap<Integer, String> memberNames;
    private final boolean readOnly;

    public ChatRoom(int roomId, ChatRoomType type, Integer otherUserId, Integer wishItemId) {
        this(roomId, type, otherUserId, wishItemId, null, false);
    }

    public ChatRoom(int roomId, ChatRoomType type, Integer otherUserId, Integer wishItemId,
                    Map<Integer, String> memberNames) {
        this(roomId, type, otherUserId, wishItemId, memberNames, false);
    }

    public ChatRoom(int roomId, ChatRoomType type, Integer otherUserId, Integer wishItemId,
                    Map<Integer, String> memberNames, boolean readOnly) {
        this.roomId = roomId;
        this.type = type;
        this.otherUserId = otherUserId;
        this.wishItemId = wishItemId;
        this.memberNames = memberNames == null ? new LinkedHashMap<>() : new LinkedHashMap<>(memberNames);
        this.readOnly = readOnly;
    }

    public int getRoomId() { return roomId; }
    public ChatRoomType getType() { return type; }
    public Integer getOtherUserId() { return otherUserId; }
    public Integer getWishItemId() { return wishItemId; }

    /** Display names of the room's members, keyed by user id. Empty when the server sent none. */
    public Map<Integer, String> getMemberNames() {
        return Collections.unmodifiableMap(memberNames);
    }

    /** True for a secret gift chat whose wish item is already bought: it can be read but not written to. */
    public boolean isReadOnly() { return readOnly; }
}
