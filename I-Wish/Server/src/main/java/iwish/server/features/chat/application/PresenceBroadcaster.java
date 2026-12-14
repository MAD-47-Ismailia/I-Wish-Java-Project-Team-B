package iwish.server.features.chat.application;

import iwish.common.chat.PresenceChange;
import iwish.common.protocol.MessageType;
import iwish.server.core.db.TransactionRunner;
import iwish.server.core.net.SessionRegistry;
import iwish.server.features.chat.domain.ChatRoomRepository;
import iwish.server.features.chat.domain.FriendIdsSource;
import iwish.server.features.chat.domain.RoomUnread;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Tells every friend of a user, and everyone they chat with, that the user came online or went offline. */
public class PresenceBroadcaster implements SessionRegistry.PresenceListener {
    /** Where a presence change is delivered; the server wraps the session registry. */
    public interface Pusher {
        void push(int recipientId, PresenceChange change);
    }

    private final TransactionRunner tx;
    private final ChatRoomRepository rooms;
    private final FriendIdsSource friends;
    private final Pusher pusher;

    public PresenceBroadcaster(TransactionRunner tx, ChatRoomRepository rooms, FriendIdsSource friends, Pusher pusher) {
        this.tx = tx;
        this.rooms = rooms;
        this.friends = friends;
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
        Set<Integer> recipients = tx.inTransaction(() -> {
            Set<Integer> ids = new LinkedHashSet<>();
            for (RoomUnread partner : rooms.findDirectRoomsWithUnread(userId)) {
                ids.add(partner.getOtherUserId());
            }
            List<Integer> friendIds = friends.friendIdsOf(userId);
            if (friendIds != null) {
                ids.addAll(friendIds);
            }
            ids.remove(userId);
            return ids;
        });
        PresenceChange change = new PresenceChange(userId, online);
        for (int recipientId : recipients) {
            pusher.push(recipientId, change);
        }
    }
}
