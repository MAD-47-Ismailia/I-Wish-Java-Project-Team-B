package iwish.server.features.chat.domain;

import java.util.List;
import java.util.Optional;

public interface ChatRoomRepository {
    Optional<ChatRoomRecord> findById(int roomId);
    Optional<ChatRoomRecord> findDirect(int userLowId, int userHighId);
    int createDirect(int userLowId, int userHighId, int createdBy);
    Optional<ChatRoomRecord> findSecretByWishItem(int wishItemId);
    int createSecret(int wishItemId, int createdBy);
    boolean isMember(int roomId, int userId);
    void addMember(int roomId, int userId);
    /** Users who joined the room and did not leave (used for the secret chat push). */
    List<Integer> findMemberIds(int roomId);
}
