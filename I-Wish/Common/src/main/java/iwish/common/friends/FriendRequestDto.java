package iwish.common.friends;

import java.io.Serializable;

public record FriendRequestDto(int friendshipId, int fromUserId, String fullName, String email) implements Serializable {
}
