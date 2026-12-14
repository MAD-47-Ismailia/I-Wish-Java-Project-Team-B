package iwish.server.features.friends.handler;

import iwish.common.friends.FriendDto;
import iwish.common.friends.FriendRequestDto;
import iwish.common.friends.FriendUserRequest;
import iwish.common.friends.SendFriendRequest;
import iwish.common.protocol.ErrorCode;
import iwish.common.protocol.Request;
import iwish.common.protocol.Response;
import iwish.server.core.db.TransactionRunner;
import iwish.server.core.net.ClientHandler;
import iwish.server.features.friends.application.AcceptFriendUseCase;
import iwish.server.features.friends.application.DeclineFriendUseCase;
import iwish.server.features.friends.application.FriendRequestView;
import iwish.server.features.friends.application.FriendView;
import iwish.server.features.friends.application.ListFriendRequestsUseCase;
import iwish.server.features.friends.application.ListFriendsUseCase;
import iwish.server.features.friends.application.RemoveFriendUseCase;
import iwish.server.features.friends.application.SendFriendRequestUseCase;
import iwish.server.features.friends.domain.FriendsError;
import iwish.server.features.friends.domain.FriendsException;
import iwish.server.features.friends.domain.UserDirectory;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Locale;
import java.util.function.Supplier;

public final class FriendsHandlers {

    private final TransactionRunner tx;
    private final UserDirectory users;
    private final ListFriendsUseCase listFriends;
    private final ListFriendRequestsUseCase listRequests;
    private final SendFriendRequestUseCase sendRequest;
    private final AcceptFriendUseCase accept;
    private final DeclineFriendUseCase decline;
    private final RemoveFriendUseCase remove;

    public FriendsHandlers(TransactionRunner tx, UserDirectory users, ListFriendsUseCase listFriends,
                           ListFriendRequestsUseCase listRequests, SendFriendRequestUseCase sendRequest,
                           AcceptFriendUseCase accept, DeclineFriendUseCase decline, RemoveFriendUseCase remove) {
        this.tx = tx;
        this.users = users;
        this.listFriends = listFriends;
        this.listRequests = listRequests;
        this.sendRequest = sendRequest;
        this.accept = accept;
        this.decline = decline;
        this.remove = remove;
    }

    public Response listFriends(Request request, ClientHandler session) {
        return run(request, () -> {
            ArrayList<FriendDto> result = new ArrayList<>();
            for (FriendView view : listFriends.execute(session.getUserId())) {
                            result.add(new FriendDto(view.profile().userId(), view.profile().fullName(),
                        view.profile().email(), view.online(), view.profile().avatar(),
                        view.profile().birthDate()));
            }
            return result;
        });
    }

    public Response listRequests(Request request, ClientHandler session) {
        return run(request, () -> {
            ArrayList<FriendRequestDto> result = new ArrayList<>();
            for (FriendRequestView view : listRequests.execute(session.getUserId())) {
                               result.add(new FriendRequestDto(view.friendshipId(), view.requester().userId(),
                        view.requester().fullName(), view.requester().email(), view.requester().avatar()));
            }
            return result;
        });
    }

    public Response sendRequest(Request request, ClientHandler session) {
        if (!(request.getPayload() instanceof SendFriendRequest payload) || payload.email() == null) {
            return malformed(request);
        }
        String email = payload.email().strip().toLowerCase(Locale.ROOT);
        return run(request, () -> {
            int recipientId = users.findIdByEmail(email)
                    .orElseThrow(() -> new FriendsException(FriendsError.USER_NOT_FOUND));
            if (recipientId == session.getUserId()) {
                throw new FriendsException(FriendsError.SELF_REQUEST);
            }
            return sendRequest.execute(session.getUserId(), recipientId) ? Boolean.TRUE : null;
        });
    }

    public Response accept(Request request, ClientHandler session) {
        if (!(request.getPayload() instanceof FriendUserRequest payload)) {
            return malformed(request);
        }
        return run(request, () -> {
            accept.execute(session.getUserId(), payload.userId());
            return null;
        });
    }

    public Response decline(Request request, ClientHandler session) {
        if (!(request.getPayload() instanceof FriendUserRequest payload)) {
            return malformed(request);
        }
        return run(request, () -> {
            decline.execute(session.getUserId(), payload.userId());
            return null;
        });
    }

    public Response remove(Request request, ClientHandler session) {
        if (!(request.getPayload() instanceof FriendUserRequest payload)) {
            return malformed(request);
        }
        return run(request, () -> {
            remove.execute(session.getUserId(), payload.userId());
            return null;
        });
    }

    private Response run(Request request, Supplier<? extends Serializable> work) {
        try {
            Serializable result = tx.inTransaction(work);
            return result == null
                    ? Response.ok(request.getType(), request.getRequestId())
                    : Response.ok(request.getType(), request.getRequestId(), result);
        } catch (FriendsException e) {
            return Response.error(request.getType(), request.getRequestId(), toErrorCode(e.error()), e.getMessage());
        }
    }

    private static Response malformed(Request request) {
        return Response.error(request.getType(), request.getRequestId(),
                ErrorCode.VALIDATION_FAILED, "Malformed request");
    }

    static ErrorCode toErrorCode(FriendsError error) {
        switch (error) {
            case SELF_REQUEST:
                return ErrorCode.VALIDATION_FAILED;
            case ALREADY_FRIENDS:
            case REQUEST_ALREADY_PENDING:
            case REQUEST_DECLINED:
                return ErrorCode.ALREADY_EXISTS;
            case NOT_FRIENDS:
                return ErrorCode.NOT_FRIENDS;
            default:
                return ErrorCode.NOT_FOUND;
        }
    }
}
