package iwish.server.features.chat.domain;

import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface ChatRoomRepository {
    Optional<ChatRoomRecord> findById(int roomId);
    Optional<ChatRoomRecord> findDirect(int userLowId, int userHighId);
    int createDirect(int userLowId, int userHighId, int createdBy);
    Optional<ChatRoomRecord> findSecretByWishItem(int wishItemId);
    int createSecret(int wishItemId, int createdBy);
    boolean isMember(int roomId, int userId);
    void addMember(int roomId, int userId);

    List<Integer> findMemberIds(int roomId);

    Map<Integer, String> findUserNames(List<Integer> userIds);

    List<RoomUnread> findDirectRoomsWithUnread(int userId);

    void markRead(int roomId, int userId);
}
