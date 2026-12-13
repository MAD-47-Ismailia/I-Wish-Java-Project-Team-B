package iwish.server.features.chat.application;

import iwish.common.chat.PresenceChange;
import iwish.common.protocol.MessageType;
import iwish.server.core.db.TransactionRunner;
import iwish.server.core.net.SessionRegistry;
import iwish.server.features.chat.domain.ChatRoomRepository;
import iwish.server.features.chat.domain.RoomUnread;
import java.util.List;

/** Tells the people a user chats with that the user came online or went offline. */
public class PresenceBroadcaster implements SessionRegistry.PresenceListener {
    /** Where a presence change is delivered; the server wraps the session registry. */
    public interface Pusher {
        void push(int recipientId, PresenceChange change);
    }

    private final TransactionRunner tx;
    private final ChatRoomRepository rooms;
    private final Pusher pusher;

    public PresenceBroadcaster(TransactionRunner tx, ChatRoomRepository rooms, Pusher pusher) {
        this.tx = tx;
        this.rooms = rooms;
        this.pusher = pusher;
    }

    public static Pusher throughSessions(final SessionRegistry sessions) {
        return new Pusher() {
            @Override
            public void push(int recipientId, PresenceChange change) {
                sessions.pushTo(recipientId, MessageType.EVENT_PRESENCE_CHANGED, change);
            }
        };
    }

    @Override
    public void onPresenceChanged(int userId, boolean online) {
        List<RoomUnread> partners = tx.inTransaction(() -> rooms.findDirectRoomsWithUnread(userId));
        PresenceChange change = new PresenceChange(userId, online);
        for (RoomUnread partner : partners) {
            pusher.push(partner.getOtherUserId(), change);
        }
    }
}
