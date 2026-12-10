package iwish.common.chat;

import java.io.Serializable;

public final class OpenDirectChatRequest implements Serializable {
    private static final long serialVersionUID = 1L;

    private final int friendId;

    public OpenDirectChatRequest(int friendId) {
        this.friendId = friendId;
    }

    public int getFriendId() { return friendId; }
}
