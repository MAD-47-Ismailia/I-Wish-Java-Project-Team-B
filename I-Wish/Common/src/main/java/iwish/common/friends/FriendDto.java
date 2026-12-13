package iwish.common.friends;

import java.io.Serializable;

public record FriendDto(int userId, String fullName, String email, boolean online) implements Serializable {
}
