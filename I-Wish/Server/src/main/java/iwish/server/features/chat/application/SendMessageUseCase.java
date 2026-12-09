package iwish.server.features.chat.application;

import iwish.common.chat.ChatMessage;
import iwish.server.features.chat.domain.ChatError;
import iwish.server.features.chat.domain.ChatException;
import iwish.server.features.chat.domain.ChatMessageRules;
import iwish.server.features.chat.domain.MessageRepository;

public class SendMessageUseCase {
    private final MessageRepository messages;
    private final ChatAccessGuard guard;

    public SendMessageUseCase(MessageRepository messages, ChatAccessGuard guard) {
        this.messages = messages;
        this.guard = guard;
    }

    public ChatMessage send(int userId, int roomId, String body) {
        if (!ChatMessageRules.isValidBody(body)) {
            throw new ChatException(ChatError.INVALID_MESSAGE);
        }
        guard.requireAccess(userId, roomId);
        return messages.insert(roomId, userId, body.trim());
    }
}
