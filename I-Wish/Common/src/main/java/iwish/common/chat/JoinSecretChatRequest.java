package iwish.common.chat;

import java.io.Serializable;

/** Payload of CHAT_JOIN_SECRET. The response payload is a ChatRoom. */
public final class JoinSecretChatRequest implements Serializable {
    private static final long serialVersionUID = 1L;

    private final int wishItemId;

    public JoinSecretChatRequest(int wishItemId) {
        this.wishItemId = wishItemId;
    }

    public int getWishItemId() { return wishItemId; }
}
