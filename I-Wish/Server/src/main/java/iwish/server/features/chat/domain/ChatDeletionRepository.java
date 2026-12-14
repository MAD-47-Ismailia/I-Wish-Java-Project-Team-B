package iwish.server.features.chat.domain;

/** Deleting chat messages and clearing a room's history for one user. */
public interface ChatDeletionRepository {
    /**
     * Soft-deletes a message (sets deleted_at) when it is in the room, sent by the user and not
     * deleted yet. Returns false when nothing matched.
     */
    boolean softDeleteOwnMessage(int roomId, long messageId, int userId);

    /**
     * Hides every message sent so far from this user (cleared_before_message_id) and marks the room read.
     * Other members are not affected.
     */
    void clearRoomFor(int roomId, int userId);

    /** The newest message id this user cleared in the room, or 0 when they never cleared it. */
    long findClearedBefore(int roomId, int userId);
}
