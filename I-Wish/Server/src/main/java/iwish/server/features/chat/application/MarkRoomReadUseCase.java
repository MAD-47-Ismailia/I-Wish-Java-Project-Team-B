package iwish.server.features.chat.application;

import iwish.server.core.db.TransactionRunner;
import iwish.server.features.chat.domain.ChatRoomRepository;

public class MarkRoomReadUseCase {
    private final TransactionRunner tx;
    private final ChatRoomRepository rooms;
    private final ChatAccessGuard guard;

    public MarkRoomReadUseCase(TransactionRunner tx, ChatRoomRepository rooms, ChatAccessGuard guard) {
        this.tx = tx;
        this.rooms = rooms;
        this.guard = guard;
    }

    public void markRead(int userId, int roomId) {
        tx.inTransaction(() -> {
            guard.requireAccess(userId, roomId);
            rooms.markRead(roomId, userId);
        });
    }
}
