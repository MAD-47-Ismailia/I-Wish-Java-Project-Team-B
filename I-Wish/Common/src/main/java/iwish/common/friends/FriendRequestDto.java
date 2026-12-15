package iwish.common.friends;

import java.io.Serializable;

public record FriendRequestDto(int friendshipId, int fromUserId, String fullName, String email, byte[] avatar)
        implements Serializable {

    public FriendRequestDto(int friendshipId, int fromUserId, String fullName, String email) {
        this(friendshipId, fromUserId, fullName, email, null);
    }
}