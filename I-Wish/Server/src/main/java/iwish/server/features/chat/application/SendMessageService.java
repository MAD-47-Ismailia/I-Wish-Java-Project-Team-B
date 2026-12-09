package iwish.server.features.chat.application;

import iwish.common.chat.ChatMessage;
import iwish.server.features.chat.domain.ChatMessageRules;
import iwish.server.features.chat.domain.MessageRepository;

public class SendMessageService {
    private final MessageRepository messages;
    private final ChatAccessGuard guard;

    public SendMessageService(MessageRepository messages, ChatAccessGuard guard) {
        this.messages = messages;
        this.guard = guard;
    }

    public ChatMessage send(int userId, int roomId, String body) {
        if (!ChatMessageRules.isValidBody(body)) {
            throw new IllegalArgumentException("Message must be 1 to 1000 characters");
        }
        guard.requireAccess(userId, roomId);
        return messages.insert(roomId, userId, body.trim());
    }
}