package iwish.server.features.chat.domain;

public interface ChatMembershipRepository {
    boolean leave(int roomId, int userId);
}
