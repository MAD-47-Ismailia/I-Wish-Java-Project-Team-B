package iwish.server.features.chat.domain;

import iwish.common.chat.ChatMessage;
import java.util.List;

public interface MessageRepository {
    ChatMessage insert(int roomId, int senderId, String body);
    List<ChatMessage> findPage(int roomId, Long beforeId, int limit);
}