package iwish.server.features.chat.domain;

import iwish.common.chat.ChatRoomType;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public final class ChatRoomRecord {
    private final int roomId;
    private final ChatRoomType type;
    private final Integer userLowId;
    private final Integer userHighId;
    private final Integer wishItemId;
    private final Map<Integer, String> memberNames;
    private final boolean readOnly;

    public ChatRoomRecord(int roomId, ChatRoomType type,
                          Integer userLowId, Integer userHighId, Integer wishItemId) {
        this(roomId, type, userLowId, userHighId, wishItemId, null, false);
    }

    private ChatRoomRecord(int roomId, ChatRoomType type, Integer userLowId, Integer userHighId,
                           Integer wishItemId, Map<Integer, String> memberNames, boolean readOnly) {
        this.roomId = roomId;
        this.type = type;
        this.userLowId = userLowId;
        this.userHighId = userHighId;
        this.wishItemId = wishItemId;
        this.memberNames = memberNames == null
                ? Collections.<Integer, String>emptyMap()
                : Collections.unmodifiableMap(new LinkedHashMap<>(memberNames));
        this.readOnly = readOnly;
    }

    public ChatRoomRecord withMemberNames(Map<Integer, String> names) {
        return new ChatRoomRecord(roomId, type, userLowId, userHighId, wishItemId, names, readOnly);
    }

    /** Copy flagged as read-only (secret chat of a bought item). Only used for the answer to the client. */
    public ChatRoomRecord withReadOnly(boolean value) {
        return new ChatRoomRecord(roomId, type, userLowId, userHighId, wishItemId, memberNames, value);
    }

    public int getRoomId() { return roomId; }
    public ChatRoomType getType() { return type; }
    public Integer getUserLowId() { return userLowId; }
    public Integer getUserHighId() { return userHighId; }
    public Integer getWishItemId() { return wishItemId; }
    public Map<Integer, String> getMemberNames() { return memberNames; }
    public boolean isReadOnly() { return readOnly; }
}
