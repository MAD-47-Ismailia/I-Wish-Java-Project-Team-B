package iwish.server.features.chat.application;

import iwish.common.chat.MessageDeletedEvent;
import iwish.common.protocol.MessageType;
import iwish.server.core.db.TransactionRunner;
import iwish.server.core.net.SessionRegistry;
import iwish.server.features.chat.domain.ChatDeletionRepository;
import iwish.server.features.chat.domain.ChatError;
import iwish.server.features.chat.domain.ChatException;
import iwish.server.features.chat.domain.ChatRoomRecord;
import iwish.server.features.chat.domain.ChatRoomRepository;
import java.util.List;

public class DeleteMessageUseCase {
    private final TransactionRunner tx;
    private final ChatDeletionRepository deletions;
    private final ChatAccessGuard guard;
    private final ChatRoomRepository rooms;
    private final SessionRegistry sessions;

    public DeleteMessageUseCase(TransactionRunner tx, ChatDeletionRepository deletions, ChatAccessGuard guard,
                                ChatRoomRepository rooms, SessionRegistry sessions) {
        this.tx = tx;
        this.deletions = deletions;
        this.guard = guard;
        this.rooms = rooms;
        this.sessions = sessions;
    }

    /**
     * Deletes one of the user's own messages. Someone else's, a missing or an already deleted one is
     * NOT_FOUND. The other members of the room get EVENT_CHAT_MESSAGE_DELETED right after it is saved.
     * A read-only (bought) secret room still allows deleting your own message.
     */
    public void delete(int userId, int roomId, long messageId) {
        List<Integer> recipients = tx.inTransaction(() -> {
            ChatRoomRecord room = guard.requireAccess(userId, roomId);
            if (!deletions.softDeleteOwnMessage(roomId, messageId, userId)) {
                throw new ChatException(ChatError.NOT_FOUND);
            }
            return RoomRecipients.otherThan(userId, room, rooms, guard);
        });
        MessageDeletedEvent event = new MessageDeletedEvent(roomId, messageId);
        for (Integer recipientId : recipients) {
            sessions.pushTo(recipientId, MessageType.EVENT_CHAT_MESSAGE_DELETED, event);
        }
    }
}
