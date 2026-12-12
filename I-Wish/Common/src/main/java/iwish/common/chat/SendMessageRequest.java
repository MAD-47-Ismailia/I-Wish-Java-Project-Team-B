package iwish.common.chat;

import java.io.Serializable;

public final class SendMessageRequest implements Serializable {
    private static final long serialVersionUID = 1L;

    private final int roomId;
    private final String body;

    public SendMessageRequest(int roomId, String body) {
        this.roomId = roomId;
        this.body = body;
    }

    public int getRoomId() { return roomId; }
    public String getBody() { return body; }
}
