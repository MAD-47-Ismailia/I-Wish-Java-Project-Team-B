package iwish.server.features.chat.application;

import iwish.common.chat.ChatMessage;
import iwish.common.chat.ChatRoomType;
import iwish.common.protocol.MessageType;
import iwish.server.core.db.TransactionRunner;
import iwish.server.core.net.SessionRegistry;
import iwish.server.features.chat.domain.ChatError;
import iwish.server.features.chat.domain.ChatException;
import iwish.server.features.chat.domain.ChatMessageRules;
import iwish.server.features.chat.domain.ChatRoomRecord;
import iwish.server.features.chat.domain.ChatRoomRepository;
import iwish.server.features.chat.domain.MessageRepository;
import java.util.ArrayList;
import java.util.List;

public class SendMessageUseCase {
    private final TransactionRunner tx;
    private final ChatRoomRepository rooms;
    private final MessageRepository messages;
    private final ChatAccessGuard guard;
    private final SessionRegistry sessions;

    public SendMessageUseCase(TransactionRunner tx, ChatRoomRepository rooms, MessageRepository messages,
                              ChatAccessGuard guard, SessionRegistry sessions) {
        this.tx = tx;
        this.rooms = rooms;
        this.messages = messages;
        this.guard = guard;
        this.sessions = sessions;
    }

    public ChatMessage send(int userId, int roomId, String body) {
        if (!ChatMessageRules.isValidBody(body)) {
            throw new ChatException(ChatError.INVALID_MESSAGE);
        }
        String text = body.trim();
        SentMessage sent = tx.inTransaction(() -> save(userId, roomId, text));

        // after the commit: push to the other members who are online
        for (Integer recipientId : sent.recipientIds) {
            sessions.pushTo(recipientId, MessageType.EVENT_CHAT_MESSAGE_RECEIVED, sent.message);
        }
        return sent.message;
    }

    /** The saved message and who should get the push. */
    private static class SentMessage {
        private final ChatMessage message;
        private final List<Integer> recipientIds;

        SentMessage(ChatMessage message, List<Integer> recipientIds) {
            this.message = message;
            this.recipientIds = recipientIds;
        }
    }

    /** Runs inside the transaction: checks access, saves the message, collects the other members. */
    private SentMessage save(int userId, int roomId, String body) {
        ChatRoomRecord room = guard.requireAccess(userId, roomId);
        ChatMessage message = messages.insert(roomId, userId, body);

        List<Integer> recipients = new ArrayList<>();
        if (room.getType() == ChatRoomType.DIRECT) {
            int other = (userId == room.getUserLowId()) ? room.getUserHighId() : room.getUserLowId();
            recipients.add(other);
        } else {
            for (Integer memberId : rooms.findMemberIds(roomId)) {
                if (memberId != userId && guard.canAccess(memberId, room)) {
                    recipients.add(memberId);
                }
            }
        }
        return new SentMessage(message, recipients);
    }
}
