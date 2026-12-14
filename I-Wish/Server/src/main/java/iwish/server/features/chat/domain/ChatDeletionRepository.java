package iwish.server.features.chat.domain;

public interface ChatDeletionRepository {
    boolean softDeleteOwnMessage(int roomId, long messageId, int userId);

    void clearRoomFor(int roomId, int userId);

    long findClearedBefore(int roomId, int userId);
}
