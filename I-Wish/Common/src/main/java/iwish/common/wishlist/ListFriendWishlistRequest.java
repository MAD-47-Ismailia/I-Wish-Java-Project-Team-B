package iwish.common.wishlist;

import java.io.Serializable;

/** Payload of WISHLIST_LIST_FRIEND. The response payload is an ArrayList of FriendWishItem. */
public final class ListFriendWishlistRequest implements Serializable {
    private static final long serialVersionUID = 1L;

    private final int friendId;

    public ListFriendWishlistRequest(int friendId) {
        this.friendId = friendId;
    }

    public int getFriendId() { return friendId; }
}
