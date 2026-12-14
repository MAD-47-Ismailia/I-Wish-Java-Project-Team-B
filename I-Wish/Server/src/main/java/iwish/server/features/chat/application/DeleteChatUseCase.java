package iwish.server.features.chat.application;

import iwish.server.core.db.TransactionRunner;
import iwish.server.features.chat.domain.ChatDeletionRepository;

public class DeleteChatUseCase {
    private final TransactionRunner tx;
    private final ChatDeletionRepository deletions;
    private final ChatAccessGuard guard;

    public DeleteChatUseCase(TransactionRunner tx, ChatDeletionRepository deletions, ChatAccessGuard guard) {
        this.tx = tx;
        this.deletions = deletions;
        this.guard = guard;
    }

    public void delete(int userId, int roomId) {
        tx.inTransaction(() -> {
            guard.requireAccess(userId, roomId);
            deletions.clearRoomFor(roomId, userId);
        });
    }
}
