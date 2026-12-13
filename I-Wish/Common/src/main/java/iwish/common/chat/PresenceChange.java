package iwish.common.chat;

import java.io.Serializable;

/** Sent to a user's chat partners when that user signs in or goes offline. */
public final class PresenceChange implements Serializable {
    private static final long serialVersionUID = 1L;

    private final int userId;
    private final boolean online;

    public PresenceChange(int userId, boolean online) {
        this.userId = userId;
        this.online = online;
    }

    public int getUserId() { return userId; }
    public boolean isOnline() { return online; }
}
