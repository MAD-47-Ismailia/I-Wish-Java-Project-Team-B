package iwish.server.features.friends;

import iwish.common.protocol.Event;
import iwish.common.protocol.MessageType;
import iwish.server.core.db.TransactionConnection;
import iwish.server.core.db.TransactionRunner;
import iwish.server.core.net.RequestDispatcher;
import iwish.server.core.net.SessionRegistry;
import iwish.server.features.contribution.api.RefundApi;
import iwish.server.features.friends.application.AcceptFriendUseCase;
import iwish.server.features.friends.application.DeclineFriendUseCase;
import iwish.server.features.friends.application.ListFriendRequestsUseCase;
import iwish.server.features.friends.application.ListFriendsUseCase;
import iwish.server.features.friends.application.RemoveFriendUseCase;
import iwish.server.features.friends.application.SendFriendRequestUseCase;
import iwish.server.features.friends.data.JdbcFriendshipRepository;
import iwish.server.features.friends.data.JdbcUserDirectory;
import iwish.server.features.friends.domain.FriendNotifier;
import iwish.server.features.friends.domain.FriendsEventPublisher;
import iwish.server.features.friends.domain.FriendshipRepository;
import iwish.server.features.friends.domain.UserDirectory;
import iwish.server.features.friends.handler.FriendsHandlers;
import iwish.server.features.notification.api.NotificationApi;
import java.util.Objects;

public final class FriendsModule {

    private final FriendsHandlers handlers;

    public FriendsModule(TransactionRunner tx, SessionRegistry sessions, NotificationApi notifications,
                         RefundApi refunds) {
        Objects.requireNonNull(tx, "tx");
        Objects.requireNonNull(sessions, "sessions");
        Objects.requireNonNull(notifications, "notifications");
        Objects.requireNonNull(refunds, "refunds");
        TransactionConnection connections = new TransactionConnection(tx);
        FriendshipRepository friendships = new JdbcFriendshipRepository(connections);
        UserDirectory users = new JdbcUserDirectory(connections);
        FriendsEventPublisher events = userId -> sessions.pushTo(userId, Event.of(MessageType.EVENT_FRIENDS_CHANGED));
        FriendNotifier notifier = new FriendNotifier() {
            @Override
            public void friendRequestSent(int recipientId, int friendshipId, String senderName) {
                notifications.saveFriendRequest(recipientId, friendshipId, senderName);
            }

            @Override
            public void friendRequestAccepted(int recipientId, int friendshipId, String friendName) {
                notifications.saveFriendAccepted(recipientId, friendshipId, friendName);
            }
        };
        AcceptFriendUseCase accept = new AcceptFriendUseCase(friendships, users, events, notifier);
        this.handlers = new FriendsHandlers(
                tx,
                users,
                new ListFriendsUseCase(friendships, users, sessions::isOnline),
                new ListFriendRequestsUseCase(friendships, users),
                new SendFriendRequestUseCase(friendships, users, notifier, accept),
                accept,
                new DeclineFriendUseCase(friendships),
                new RemoveFriendUseCase(friendships, events, refunds));
    }

    public void register(RequestDispatcher dispatcher) {
        Objects.requireNonNull(dispatcher, "dispatcher");
        dispatcher.register(MessageType.FRIENDS_LIST, handlers::listFriends);
        dispatcher.register(MessageType.FRIENDS_LIST_REQUESTS, handlers::listRequests);
        dispatcher.register(MessageType.FRIENDS_SEND_REQUEST, handlers::sendRequest);
        dispatcher.register(MessageType.FRIENDS_ACCEPT, handlers::accept);
        dispatcher.register(MessageType.FRIENDS_DECLINE, handlers::decline);
        dispatcher.register(MessageType.FRIENDS_REMOVE, handlers::remove);
    }
}
