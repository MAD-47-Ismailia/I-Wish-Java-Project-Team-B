package iwish.server.features.chat.application;

import iwish.common.chat.ChatMessage;
import iwish.server.core.db.TransactionRunner;
import iwish.server.features.chat.domain.ChatDeletionRepository;
import iwish.server.features.chat.domain.MessageRepository;
import java.util.ArrayList;
import java.util.List;

public class ListMessagesUseCase {
    public static final int PAGE_SIZE = 100;
    private final TransactionRunner tx;
    private final MessageRepository messages;
    private final ChatAccessGuard guard;
    private final ChatDeletionRepository deletions;

    public ListMessagesUseCase(TransactionRunner tx, MessageRepository messages, ChatAccessGuard guard,
            ChatDeletionRepository deletions) {
        this.tx = tx;
        this.messages = messages;
        this.guard = guard;
        this.deletions = deletions;
    }

    /**
     * One page, oldest first. Messages the user cleared with "Delete chat" are left out, and the text
     * of deleted messages is blanked so it never reaches a client.
     */
    public List<ChatMessage> list(int userId, int roomId, Long beforeId) {
        return tx.inTransaction(() -> {
            guard.requireAccess(userId, roomId);
            long clearedBefore = deletions.findClearedBefore(roomId, userId);
            List<ChatMessage> visible = new ArrayList<>();
            for (ChatMessage message : messages.findPage(roomId, beforeId, PAGE_SIZE)) {
                if (message.getMessageId() <= clearedBefore) {
                    continue;
                }
                if (message.isDeleted()) {
                    message = new ChatMessage(message.getMessageId(), message.getRoomId(),
                            message.getSenderId(), "", message.getSentAt(), true);
                }
                visible.add(message);
            }
            return visible;
        });
    }
}
