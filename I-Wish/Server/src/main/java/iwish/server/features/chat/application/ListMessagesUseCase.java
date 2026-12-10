package iwish.server.features.chat.application;

import iwish.common.chat.ChatMessage;
import iwish.server.core.db.TransactionRunner;
import iwish.server.features.chat.domain.MessageRepository;
import java.util.List;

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

    /** Checks access, then loads one page (oldest first), in one transaction. */
    public List<ChatMessage> list(int userId, int roomId, Long beforeId) {
        return tx.inTransaction(() -> {
            guard.requireAccess(userId, roomId);
            return messages.findPage(roomId, beforeId, PAGE_SIZE);
        });
    }
}
