package iwish.common.chat;

import java.io.Serializable;

/** Payload of CHAT_OPEN_DIRECT. The response payload is a ChatRoom. */
public final class OpenDirectChatRequest implements Serializable {
    private static final long serialVersionUID = 1L;

    private final int friendId;

    public OpenDirectChatRequest(int friendId) {
        this.friendId = friendId;
    }

    public int getFriendId() { return friendId; }
}
