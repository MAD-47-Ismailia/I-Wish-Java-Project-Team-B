package iwish.server.features.chat.application;

import iwish.common.chat.ChatRoomSummary;
import iwish.server.core.db.TransactionRunner;
import iwish.server.core.net.SessionRegistry;
import iwish.server.features.chat.domain.ChatRoomRepository;
import iwish.server.features.chat.domain.RoomUnread;
import java.util.ArrayList;
import java.util.List;

public class ListRoomSummariesUseCase {
    private final TransactionRunner tx;
    private final ChatRoomRepository rooms;
    private final SessionRegistry sessions;

    public ListRoomSummariesUseCase(TransactionRunner tx, ChatRoomRepository rooms, SessionRegistry sessions) {
        this.tx = tx;
        this.rooms = rooms;
        this.sessions = sessions;
    }

    public List<ChatRoomSummary> list(int userId) {
        List<RoomUnread> found = tx.inTransaction(() -> rooms.findDirectRoomsWithUnread(userId));
        List<ChatRoomSummary> result = new ArrayList<>();
        for (RoomUnread room : found) {
            result.add(new ChatRoomSummary(room.getRoomId(), room.getOtherUserId(),
                    room.getUnreadCount(), sessions.isOnline(room.getOtherUserId())));
        }
        return result;
    }
}
