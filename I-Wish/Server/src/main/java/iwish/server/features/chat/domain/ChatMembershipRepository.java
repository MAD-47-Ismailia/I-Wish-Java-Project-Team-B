package iwish.server.features.chat.domain;

/** Leaving a room. Joining again goes through ChatRoomRepository.addMember. */
public interface ChatMembershipRepository {
    /** Marks the user's membership as left (left_at). Returns false when they had no active membership. */
    boolean leave(int roomId, int userId);
}
