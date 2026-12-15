package iwish.server.features.chat.application;

import iwish.common.chat.ChatRoomType;
import iwish.server.core.db.TransactionRunner;
import iwish.server.features.chat.domain.ChatDeletionRepository;
import iwish.server.features.chat.domain.ChatError;
import iwish.server.features.chat.domain.ChatException;
import iwish.server.features.chat.domain.ChatMembershipRepository;
import iwish.server.features.chat.domain.ChatRoomRecord;
import iwish.server.features.chat.domain.ChatRoomRepository;
import java.util.Optional;

public class LeaveSecretChatUseCase {
    private final TransactionRunner tx;
    private final ChatRoomRepository rooms;
    private final ChatMembershipRepository memberships;
    private final ChatDeletionRepository deletions;

    public LeaveSecretChatUseCase(TransactionRunner tx, ChatRoomRepository rooms,
                                  ChatMembershipRepository memberships, ChatDeletionRepository deletions) {
        this.tx = tx;
        this.rooms = rooms;
        this.memberships = memberships;
        this.deletions = deletions;
    }

    public void leave(int userId, int roomId, boolean clearHistory) {
        tx.inTransaction(() -> {
            Optional<ChatRoomRecord> found = rooms.findById(roomId);
            if (found.isEmpty()) {
                throw new ChatException(ChatError.NOT_FOUND);
            }
            ChatRoomRecord room = found.get();
            if (room.getType() == ChatRoomType.DIRECT) {
                boolean participant = userId == room.getUserLowId() || userId == room.getUserHighId();
                throw new ChatException(participant ? ChatError.CANNOT_LEAVE : ChatError.NOT_FOUND);
            }
            if (!rooms.isMember(roomId, userId)) {
                throw new ChatException(ChatError.NOT_FOUND);
            }
            if (clearHistory) {
                deletions.clearRoomFor(roomId, userId);
            }
            memberships.leave(roomId, userId);
        });
    }
}
