package iwish.server.features.chat;

import iwish.common.protocol.MessageType;
import iwish.server.core.db.TransactionConnection;
import iwish.server.core.db.TransactionRunner;
import iwish.server.core.net.RequestDispatcher;
import iwish.server.core.net.SessionRegistry;
import iwish.server.features.chat.application.ChatAccessGuard;
import iwish.server.features.chat.application.JoinSecretChatUseCase;
import iwish.server.features.chat.application.ListMessagesUseCase;
import iwish.server.features.chat.application.ListRoomSummariesUseCase;
import iwish.server.features.chat.application.MarkRoomReadUseCase;
import iwish.server.features.chat.application.OpenDirectChatUseCase;
import iwish.server.features.chat.application.PresenceBroadcaster;
import iwish.server.features.chat.application.SendMessageUseCase;
import iwish.server.features.chat.data.JdbcChatRoomRepository;
import iwish.server.features.chat.data.JdbcMessageRepository;
import iwish.server.features.chat.domain.ChatRoomRepository;
import iwish.server.features.chat.domain.MessageRepository;
import iwish.server.features.chat.handler.JoinSecretChatHandler;
import iwish.server.features.chat.handler.ListMessagesHandler;
import iwish.server.features.chat.handler.ListRoomsHandler;
import iwish.server.features.chat.handler.MarkRoomReadHandler;
import iwish.server.features.chat.handler.OpenDirectChatHandler;
import iwish.server.features.chat.handler.SendMessageHandler;
import iwish.server.features.friends.api.FriendsApi;
import iwish.server.features.wishlist.api.WishlistApi;

public class ChatModule {
    private final OpenDirectChatUseCase openDirect;
    private final JoinSecretChatUseCase joinSecret;
    private final ListMessagesUseCase listMessages;
    private final SendMessageUseCase sendMessage;
    private final ListRoomSummariesUseCase listRooms;
    private final MarkRoomReadUseCase markRead;

    public ChatModule(TransactionRunner tx, SessionRegistry sessions, FriendsApi friends, WishlistApi wishlist) {
        TransactionConnection connections = new TransactionConnection(tx);
        ChatRoomRepository rooms = new JdbcChatRoomRepository(connections);
        MessageRepository messages = new JdbcMessageRepository(connections);
        ChatAccessGuard guard = new ChatAccessGuard(rooms, friends, wishlist);

        this.openDirect = new OpenDirectChatUseCase(tx, rooms, friends);
        this.joinSecret = new JoinSecretChatUseCase(tx, rooms, friends, wishlist);
        this.listMessages = new ListMessagesUseCase(tx, messages, guard);
        this.sendMessage = new SendMessageUseCase(tx, rooms, messages, guard, sessions);
        this.listRooms = new ListRoomSummariesUseCase(tx, rooms, sessions);
        this.markRead = new MarkRoomReadUseCase(tx, rooms, guard);
        sessions.setPresenceListener(new PresenceBroadcaster(tx, rooms, PresenceBroadcaster.throughSessions(sessions)));
    }

    public void register(RequestDispatcher dispatcher) {
        dispatcher.register(MessageType.CHAT_OPEN_DIRECT, new OpenDirectChatHandler(openDirect));
        dispatcher.register(MessageType.CHAT_JOIN_SECRET, new JoinSecretChatHandler(joinSecret));
        dispatcher.register(MessageType.CHAT_LIST_MESSAGES, new ListMessagesHandler(listMessages));
        dispatcher.register(MessageType.CHAT_SEND_MESSAGE, new SendMessageHandler(sendMessage));
        dispatcher.register(MessageType.CHAT_LIST_ROOMS, new ListRoomsHandler(listRooms));
        dispatcher.register(MessageType.CHAT_MARK_READ, new MarkRoomReadHandler(markRead));
    }
}
