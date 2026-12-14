package iwish.client.features.friends.application;

import iwish.client.core.network.ServerTransport;
import iwish.client.core.network.ServiceException;
import iwish.client.core.network.UserMessages;
import iwish.common.friends.FriendDto;
import iwish.common.friends.FriendRequestDto;
import iwish.common.friends.FriendUserRequest;
import iwish.common.friends.SendFriendRequest;
import iwish.common.protocol.ErrorCode;
import iwish.common.protocol.MessageType;
import iwish.common.protocol.Request;
import iwish.common.protocol.Response;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

public final class FriendsService {

    public static final String MSG_NO_SUCH_USER = "No i-Wish user has this email.";
    public static final String MSG_ALREADY_EXISTS = "You are already friends, or a request between you is pending.";
    public static final String MSG_REQUEST_NOT_FOUND = "This friend request is no longer available.";
    public static final String MSG_NOT_FRIENDS = "You are not friends with this user.";
    public static final String MSG_INVALID = "You cannot send a friend request to yourself.";
    public static final String MSG_SERVER_ERROR = UserMessages.GENERIC;

    private final ServerTransport connection;

    public FriendsService(ServerTransport connection) {
        this.connection = Objects.requireNonNull(connection, "connection");
    }

    public List<Friend> listFriends() {
        List<Friend> friends = new ArrayList<>();
        for (Object item : readList(send(MessageType.FRIENDS_LIST, null), MSG_SERVER_ERROR)) {
            if (item instanceof FriendDto dto) {
                friends.add(new Friend(dto.userId(), dto.fullName(), dto.email(), dto.online(), dto.avatar(),
                        dto.birthDate()));
            }
        }
        return friends;
    }

    public List<FriendRequest> listFriendRequests() {
        List<FriendRequest> requests = new ArrayList<>();
        for (Object item : readList(send(MessageType.FRIENDS_LIST_REQUESTS, null), MSG_SERVER_ERROR)) {
            if (item instanceof FriendRequestDto dto) {
                requests.add(new FriendRequest(dto.friendshipId(), dto.fromUserId(), dto.fullName(), dto.email(), dto.avatar()));
            }
        }
        return requests;
    }

    public int pendingRequestCount() {
        return listFriendRequests().size();
    }

    /** Returns true when that person had already sent us a request, so we are now friends. */
    public boolean sendFriendRequest(String email) {
        String normalized = email == null ? "" : email.strip().toLowerCase(Locale.ROOT);
        Response response = send(MessageType.FRIENDS_SEND_REQUEST, new SendFriendRequest(normalized));
        check(response, MSG_NO_SUCH_USER);
        return Boolean.TRUE.equals(response.getPayload());
    }

    public void acceptFriendRequest(FriendRequest request) {
        check(send(MessageType.FRIENDS_ACCEPT, new FriendUserRequest(request.fromUserId())), MSG_REQUEST_NOT_FOUND);
    }

    public void declineFriendRequest(FriendRequest request) {
        check(send(MessageType.FRIENDS_DECLINE, new FriendUserRequest(request.fromUserId())), MSG_REQUEST_NOT_FOUND);
    }

    public void removeFriend(int userId) {
        check(send(MessageType.FRIENDS_REMOVE, new FriendUserRequest(userId)), MSG_NOT_FRIENDS);
    }

    private Response send(MessageType type, Serializable payload) {
        return connection.send(payload == null ? Request.of(type) : Request.of(type, payload));
    }

    private static List<?> readList(Response response, String notFoundMessage) {
        check(response, notFoundMessage);
        if (!(response.getPayload() instanceof List<?> items)) {
            throw new ServiceException(ErrorCode.SERVER_ERROR, MSG_SERVER_ERROR);
        }
        return items;
    }

    private static void check(Response response, String notFoundMessage) {
        if (response.isSuccess()) {
            return;
        }
        ErrorCode code = response.getError() == null ? ErrorCode.SERVER_ERROR : response.getError();
        switch (code) {
            case NOT_FOUND:
                throw new ServiceException(code, notFoundMessage);
            case ALREADY_EXISTS:
                String message = response.getMessage();
                throw new ServiceException(code, message == null || message.isBlank() ? MSG_ALREADY_EXISTS : message);
            case NOT_FRIENDS:
                throw new ServiceException(code, MSG_NOT_FRIENDS);
            case VALIDATION_FAILED:
                throw new ServiceException(code, MSG_INVALID);
            default:
                throw new ServiceException(code, MSG_SERVER_ERROR);
        }
    }
}
