package iwish.common.friends;

import java.io.Serializable;

public record SendFriendRequest(String email) implements Serializable {
}
