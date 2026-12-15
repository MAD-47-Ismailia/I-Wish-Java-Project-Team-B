package iwish.client.core.navigation;

import iwish.common.chat.ChatRoomType;
import java.util.Arrays;
import java.util.Objects;

public final class ChatRoomArgs {

    private final int friendId;
    private final String friendName;
    private final byte[] friendAvatar;
    private final ChatRoomType roomType;
    private final Integer wishItemId;

    public ChatRoomArgs(int friendId,
                        String friendName,
                        byte[] friendAvatar,
                        ChatRoomType roomType,
                        Integer wishItemId) {
        this.friendId = friendId;
        this.friendName = Objects.requireNonNull(friendName, "friendName");
        this.friendAvatar = friendAvatar == null ? null : Arrays.copyOf(friendAvatar, friendAvatar.length);
        this.roomType = Objects.requireNonNull(roomType, "roomType");
        this.wishItemId = wishItemId;
    }

    public static ChatRoomArgs direct(int friendId, String friendName, byte[] friendAvatar) {
        return new ChatRoomArgs(friendId, friendName, friendAvatar, ChatRoomType.DIRECT, null);
    }

    public static ChatRoomArgs secret(int friendId, String friendName, byte[] friendAvatar, int wishItemId) {
        return new ChatRoomArgs(friendId, friendName, friendAvatar, ChatRoomType.GIFT_SECRET, wishItemId);
    }

    public int getFriendId() {
        return friendId;
    }

    public String getFriendName() {
        return friendName;
    }

    public byte[] getFriendAvatar() {
        return friendAvatar == null ? null : Arrays.copyOf(friendAvatar, friendAvatar.length);
    }

    public boolean hasFriendAvatar() {
        return friendAvatar != null && friendAvatar.length > 0;
    }

    public ChatRoomType getRoomType() {
        return roomType;
    }

    public Integer getWishItemId() {
        return wishItemId;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof ChatRoomArgs other)) {
            return false;
        }
        return friendId == other.friendId
                && Objects.equals(friendName, other.friendName)
                && Arrays.equals(friendAvatar, other.friendAvatar)
                && roomType == other.roomType
                && Objects.equals(wishItemId, other.wishItemId);
    }

    @Override
    public int hashCode() {
        int result = Objects.hash(friendId, friendName, roomType, wishItemId);
        result = 31 * result + Arrays.hashCode(friendAvatar);
        return result;
    }

    @Override
    public String toString() {
        int avatarLength = friendAvatar == null ? 0 : friendAvatar.length;
        return "ChatRoomArgs[friendId=" + friendId
                + ", friendName=" + friendName
                + ", friendAvatarBytes=" + avatarLength
                + ", roomType=" + roomType
                + ", wishItemId=" + wishItemId + "]";
    }
}
