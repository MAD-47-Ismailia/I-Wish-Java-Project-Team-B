package iwish.server.features.chat.application;

import iwish.common.chat.ChatMessage;
import iwish.server.core.db.TransactionRunner;
import iwish.server.features.chat.domain.MessageRepository;
import java.util.List;
import java.util.function.Supplier;

public class ListMessagesUseCase {
    public static final int PAGE_SIZE = 100;
    private final TransactionRunner tx;
    private final MessageRepository messages;
    private final ChatAccessGuard guard;

    public ListMessagesUseCase(TransactionRunner tx, MessageRepository messages, ChatAccessGuard guard) {
        this.tx = tx;
        this.messages = messages;
        this.guard = guard;
    }

    public List<ChatMessage> list(int userId, int roomId, Long beforeId) {
        return tx.inTransaction(new ListWork(userId, roomId, beforeId));
    }

    /** Runs inside one transaction: checks access, then loads one page (oldest first). */
    private class ListWork implements Supplier<List<ChatMessage>> {
        private final int userId;
        private final int roomId;
        private final Long beforeId;

        ListWork(int userId, int roomId, Long beforeId) {
            this.userId = userId;
            this.roomId = roomId;
            this.beforeId = beforeId;
        }

        @Override
        public List<ChatMessage> get() {
            guard.requireAccess(userId, roomId);
            return messages.findPage(roomId, beforeId, PAGE_SIZE);
        }
    }
}
