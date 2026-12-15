package iwish.client.features.friends.application;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import iwish.client.core.network.FakeTransport;
import iwish.client.core.network.ServiceException;
import iwish.common.friends.FriendDto;
import iwish.common.friends.FriendRequestDto;
import iwish.common.friends.FriendUserRequest;
import iwish.common.friends.SendFriendRequest;
import iwish.common.protocol.ErrorCode;
import iwish.common.protocol.MessageType;
import iwish.common.protocol.Response;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class FriendsServiceTest {

    @Test
    void listFriends_mapsServerFriends() {
        FakeTransport server = new FakeTransport().on(MessageType.FRIENDS_LIST, r -> Response.ok(r.getType(),
                r.getRequestId(), new ArrayList<>(List.of(new FriendDto(4, "Nada", "nada@iwish.com", true)))));
        List<Friend> friends = new FriendsService(server).listFriends();
        assertEquals(List.of(new Friend(4, "Nada", "nada@iwish.com", true)), friends);
    }

    @Test
    void listFriendsAndRequests_keepProfilePhotos() {
        byte[] photo = {1, 2, 3};
        FakeTransport server = new FakeTransport()
                .on(MessageType.FRIENDS_LIST, r -> Response.ok(r.getType(), r.getRequestId(),
                        new ArrayList<>(List.of(new FriendDto(4, "Nada", "nada@iwish.com", true, photo)))))
                .on(MessageType.FRIENDS_LIST_REQUESTS, r -> Response.ok(r.getType(), r.getRequestId(),
                        new ArrayList<>(List.of(new FriendRequestDto(9, 5, "Sara", "sara@iwish.com", photo)))));
        FriendsService service = new FriendsService(server);
        assertArrayEquals(photo, service.listFriends().get(0).avatar());
        assertArrayEquals(photo, service.listFriendRequests().get(0).avatar());
    }

    @Test
    void listFriends_keepsBirthDate() {
        java.time.LocalDate birthDate = java.time.LocalDate.of(2004, 2, 4);
        FakeTransport server = new FakeTransport().on(MessageType.FRIENDS_LIST, r -> Response.ok(r.getType(),
                r.getRequestId(), new ArrayList<>(List.of(new FriendDto(4, "Nada", "nada@iwish.com", true, null, birthDate)))));
        assertEquals(birthDate, new FriendsService(server).listFriends().get(0).birthDate());
    }

    @Test
    void listFriendRequests_mapsServerRequests() {
        FakeTransport server = new FakeTransport().on(MessageType.FRIENDS_LIST_REQUESTS, r -> Response.ok(r.getType(),
                r.getRequestId(), new ArrayList<>(List.of(new FriendRequestDto(9, 5, "Sara", "sara@iwish.com")))));
        FriendsService service = new FriendsService(server);
        assertEquals(List.of(new FriendRequest(9, 5, "Sara", "sara@iwish.com")), service.listFriendRequests());
        assertEquals(1, service.pendingRequestCount());
    }

    @Test
    void sendFriendRequest_sendsNormalizedEmail() {
        FakeTransport server = new FakeTransport();
        new FriendsService(server).sendFriendRequest("  Omar@IWish.com ");
        assertEquals(new SendFriendRequest("omar@iwish.com"),
                server.sent(MessageType.FRIENDS_SEND_REQUEST).get(0).getPayload());
    }

    @Test
    void sendFriendRequest_unknownEmail_throwsReadableMessage() {
        FakeTransport server = new FakeTransport().on(MessageType.FRIENDS_SEND_REQUEST,
                r -> Response.error(r.getType(), r.getRequestId(), ErrorCode.NOT_FOUND, "x"));
        ServiceException error = assertThrows(ServiceException.class,
                () -> new FriendsService(server).sendFriendRequest("nobody@iwish.com"));
        assertEquals(FriendsService.MSG_NO_SUCH_USER, error.getMessage());
    }

    @Test
    void sendFriendRequest_crossedRequest_reportsNowFriends() {
        FakeTransport server = new FakeTransport().on(MessageType.FRIENDS_SEND_REQUEST,
                r -> Response.ok(r.getType(), r.getRequestId(), Boolean.TRUE));
        assertTrue(new FriendsService(server).sendFriendRequest("sara@iwish.com"));
    }

    @Test
    void sendFriendRequest_declined_showsServerReason() {
        FakeTransport server = new FakeTransport().on(MessageType.FRIENDS_SEND_REQUEST,
                r -> Response.error(r.getType(), r.getRequestId(), ErrorCode.ALREADY_EXISTS, "They declined."));
        ServiceException error = assertThrows(ServiceException.class,
                () -> new FriendsService(server).sendFriendRequest("sara@iwish.com"));
        assertEquals("They declined.", error.getMessage());
    }

    @Test
    void acceptFriendRequest_sendsRequesterId() {
        FakeTransport server = new FakeTransport();
        new FriendsService(server).acceptFriendRequest(new FriendRequest(9, 5, "Sara", "sara@iwish.com"));
        assertEquals(new FriendUserRequest(5), server.sent(MessageType.FRIENDS_ACCEPT).get(0).getPayload());
    }
}
