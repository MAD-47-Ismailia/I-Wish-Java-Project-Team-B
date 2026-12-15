package iwish.server.features.chat.application;

import iwish.common.chat.ChatMessage;
import iwish.common.protocol.MessageType;
import iwish.server.core.db.TransactionRunner;
import iwish.server.core.net.SessionRegistry;
import iwish.server.features.chat.domain.ChatError;
import iwish.server.features.chat.domain.ChatException;
import iwish.server.features.chat.domain.ChatMessageRules;
import iwish.server.features.chat.domain.ChatRoomRecord;
import iwish.server.features.chat.domain.ChatRoomRepository;
import iwish.server.features.chat.domain.MessageRepository;
import iwish.server.features.wishlist.api.WishlistApi;
import java.util.List;

public class SendMessageUseCase {
    private final TransactionRunner tx;
    private final ChatRoomRepository rooms;
    private final MessageRepository messages;
    private final ChatAccessGuard guard;
    private final SessionRegistry sessions;
    private final WishlistApi wishlist;

    public SendMessageUseCase(TransactionRunner tx, ChatRoomRepository rooms, MessageRepository messages,
                              ChatAccessGuard guard, SessionRegistry sessions, WishlistApi wishlist) {
        this.tx = tx;
        this.rooms = rooms;
        this.messages = messages;
        this.guard = guard;
        this.sessions = sessions;
        this.wishlist = wishlist;
    }

    public ChatMessage send(int userId, int roomId, String body) {
        if (!ChatMessageRules.isValidBody(body)) {
            throw new ChatException(ChatError.INVALID_MESSAGE);
        }
        String text = body.trim();
        SentMessage sent = tx.inTransaction(() -> save(userId, roomId, text));

        for (Integer recipientId : sent.recipientIds) {
            sessions.pushTo(recipientId, MessageType.EVENT_CHAT_MESSAGE_RECEIVED, sent.message);
        }
        return sent.message;
    }

    private static class SentMessage {
        private final ChatMessage message;
        private final List<Integer> recipientIds;

        SentMessage(ChatMessage message, List<Integer> recipientIds) {
            this.message = message;
            this.recipientIds = recipientIds;
        }
    }

    private SentMessage save(int userId, int roomId, String body) {
        ChatRoomRecord room = guard.requireAccess(userId, roomId);
        if (SecretRoomRules.isReadOnly(wishlist, room)) {
            throw new ChatException(ChatError.ROOM_READ_ONLY);
        }
        ChatMessage message = messages.insert(roomId, userId, body);
        return new SentMessage(message, RoomRecipients.otherThan(userId, room, rooms, guard));
    }
}
