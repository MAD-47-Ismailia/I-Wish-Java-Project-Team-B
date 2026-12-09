package iwish.server.features.chat.application;

import iwish.common.chat.ChatMessage;
import iwish.server.features.chat.domain.MessageRepository;
import java.util.List;

public class ListMessagesService {
    public static final int PAGE_SIZE = 100;
    private final MessageRepository messages;
    private final ChatAccessGuard guard;

    public ListMessagesService(MessageRepository messages, ChatAccessGuard guard) {
        this.messages = messages;
        this.guard = guard;
    }

    public List<ChatMessage> list(int userId, int roomId, Long beforeId) {
        guard.requireAccess(userId, roomId);
        return messages.findPage(roomId, beforeId, PAGE_SIZE);
    }
}