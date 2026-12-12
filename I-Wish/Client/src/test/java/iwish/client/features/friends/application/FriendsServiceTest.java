package iwish.client.features.friends.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class FriendsServiceTest {

    private FriendsService service() {
        return new FriendsService(
                List.of(new Friend(2, "Mariam", "mariam@iwish.local", true)),
                List.of(new FriendRequest(1, 6, "Sara", "sara@iwish.local")));
    }

    @Test
    void acceptFriendRequest_movesRequestToFriends() {
        FriendsService service = service();
        service.acceptFriendRequest(1);
        assertEquals(0, service.pendingRequestCount());
        assertEquals(2, service.listFriends().size());
    }

    @Test
    void declineFriendRequest_removesRequestOnly() {
        FriendsService service = service();
        service.declineFriendRequest(1);
        assertEquals(0, service.pendingRequestCount());
        assertEquals(1, service.listFriends().size());
        assertThrows(IllegalStateException.class, () -> service.declineFriendRequest(1));
    }

    @Test
    void sendFriendRequest_existingFriendOrDuplicate_throws() {
        FriendsService service = service();
        assertThrows(IllegalStateException.class, () -> service.sendFriendRequest(" MARIAM@iwish.local "));
        service.sendFriendRequest("omar@iwish.local");
        assertTrue(service.isRequestSentTo("Omar@iwish.local"));
        assertThrows(IllegalStateException.class, () -> service.sendFriendRequest("omar@iwish.local"));
    }

    @Test
    void sendFriendRequest_toSomeoneWhoAskedYou_acceptsTheirRequest() {
        FriendsService service = service();
        service.sendFriendRequest("sara@iwish.local");
        assertEquals(0, service.pendingRequestCount());
        assertEquals(2, service.listFriends().size());
    }

    @Test
    void removeFriend_dropsFriend() {
        FriendsService service = service();
        service.removeFriend(2);
        assertTrue(service.listFriends().isEmpty());
    }
}
