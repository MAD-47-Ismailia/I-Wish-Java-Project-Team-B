package iwish.server.features.chat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import iwish.common.chat.ChatMessage;
import iwish.common.chat.ChatRoom;
import iwish.common.chat.JoinSecretChatRequest;
import iwish.common.chat.LeaveChatRequest;
import iwish.common.chat.ListMessagesRequest;
import iwish.common.chat.OpenDirectChatRequest;
import iwish.common.chat.SendMessageRequest;
import iwish.common.protocol.ErrorCode;
import iwish.common.protocol.MessageType;
import iwish.common.protocol.Request;
import iwish.common.protocol.Response;
import iwish.server.core.db.Database;
import iwish.server.core.db.TransactionConnection;
import iwish.server.core.db.TransactionRunner;
import iwish.server.core.net.RequestDispatcher;
import iwish.server.core.net.SessionRegistry;
import iwish.server.features.chat.application.ChatAccessGuard;
import iwish.server.features.chat.application.RoomRecipients;
import iwish.server.features.chat.data.JdbcChatRoomRepository;
import iwish.server.features.chat.domain.ChatRoomRepository;
import iwish.server.features.friends.application.FriendsApiImpl;
import iwish.server.features.friends.data.JdbcFriendshipRepository;
import iwish.server.features.wishlist.application.WishlistApiImpl;
import iwish.server.features.wishlist.data.JdbcWishItemRepository;
import java.io.Serializable;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Secret chat of wish item 3 (owner: user 3; users 2 and 5 are friends of the owner), as in ChatFeatureTest.
 * Assumes seeded item 3 is OPEN at the start.
 */
class LeaveReadOnlyFeatureTest {
    private static final int ITEM = 3;

    @TempDir
    Path tempDir;

    private Database database;
    private TransactionRunner tx;
    private RequestDispatcher dispatcher;
    private SessionRegistry sessions;
    private WishlistApiImpl wishlist;
    private JdbcWishItemRepository wishItems;
    private ChatRoomRepository rooms;
    private ChatAccessGuard guard;

    @BeforeEach
    void setUp() {
        database = new Database(tempDir.resolve("leave-readonly-test-db"));
        database.initialize();
        tx = new TransactionRunner(database);
        TransactionConnection connections = new TransactionConnection(tx);
        sessions = new SessionRegistry();
        dispatcher = new RequestDispatcher();
        FriendsApiImpl friends = new FriendsApiImpl(new JdbcFriendshipRepository(connections));
        wishItems = new JdbcWishItemRepository(connections);
        wishlist = new WishlistApiImpl(wishItems);
        new ChatModule(tx, sessions, friends, wishlist).register(dispatcher);
        rooms = new JdbcChatRoomRepository(connections);
        guard = new ChatAccessGuard(rooms, friends, wishlist);
    }

    @AfterEach
    void tearDown() {
        database.shutdown();
    }

    @Test
    void secretRoomOfOpenItem_isWritable() {
        ChatRoom room = join(2);

        assertFalse(room.isReadOnly());
        assertTrue(call(2, MessageType.CHAT_SEND_MESSAGE, new SendMessageRequest(room.getRoomId(), "hi")).isSuccess());
    }

    @Test
    void afterBought_sendIsRefusedWithReadOnly_butHistoryCanStillBeRead() {
        ChatRoom room = join(2);
        send(2, room.getRoomId(), "before");

        assertTrue(markBought());

        Response refused = call(2, MessageType.CHAT_SEND_MESSAGE, new SendMessageRequest(room.getRoomId(), "after"));
        assertEquals(ErrorCode.ROOM_READ_ONLY, refused.getError());
        assertEquals(1, listed(2, room.getRoomId()).size());
        assertTrue(join(2).isReadOnly());
        assertTrue(join(5).isReadOnly());
    }

    @Test
    void directChat_isNeverReadOnly_evenWhenAnItemIsBought() {
        markBought();
        ChatRoom direct = (ChatRoom) call(2, MessageType.CHAT_OPEN_DIRECT, new OpenDirectChatRequest(3)).getPayload();

        assertFalse(direct.isReadOnly());
        assertTrue(call(2, MessageType.CHAT_SEND_MESSAGE, new SendMessageRequest(direct.getRoomId(), "still ok")).isSuccess());
    }

    @Test
    void leave_stopsAccessAndRecipients_rejoinBringsThemBack() {
        ChatRoom room = join(2);
        join(5);
        int roomId = room.getRoomId();
        send(5, roomId, "one");
        assertTrue(recipientsOf(5, roomId).contains(2));

        assertTrue(call(2, MessageType.CHAT_LEAVE_SECRET, new LeaveChatRequest(roomId, false)).isSuccess());

        assertFalse(recipientsOf(5, roomId).contains(2));
        assertEquals(ErrorCode.NOT_FOUND,
                call(2, MessageType.CHAT_LIST_MESSAGES, new ListMessagesRequest(roomId, null)).getError());
        assertEquals(ErrorCode.NOT_FOUND,
                call(2, MessageType.CHAT_SEND_MESSAGE, new SendMessageRequest(roomId, "ghost")).getError());
        assertEquals(ErrorCode.NOT_FOUND, call(2, MessageType.CHAT_LEAVE_SECRET, new LeaveChatRequest(roomId, false)).getError());

        join(2);
        assertTrue(recipientsOf(5, roomId).contains(2));
        assertEquals(1, listed(2, roomId).size());
    }

    @Test
    void leaveWithClearHistory_hidesOldMessagesAfterRejoin_newOnesShow() {
        ChatRoom room = join(2);
        join(5);
        int roomId = room.getRoomId();
        send(5, roomId, "old");

        assertTrue(call(2, MessageType.CHAT_LEAVE_SECRET, new LeaveChatRequest(roomId, true)).isSuccess());
        send(5, roomId, "while away");
        join(2);
        send(5, roomId, "new");

        List<ChatMessage> seen = listed(2, roomId);
        assertEquals(2, seen.size());
        assertEquals("while away", seen.get(0).getBody());
    }

    @Test
    void leave_directRoomOrStrangerOrMalformed_refused() {
        int direct = ((ChatRoom) call(2, MessageType.CHAT_OPEN_DIRECT, new OpenDirectChatRequest(3)).getPayload()).getRoomId();
        ChatRoom secret = join(2);

        assertEquals(ErrorCode.VALIDATION_FAILED, call(2, MessageType.CHAT_LEAVE_SECRET, new LeaveChatRequest(direct, false)).getError());
        assertEquals(ErrorCode.NOT_FOUND, call(5, MessageType.CHAT_LEAVE_SECRET, new LeaveChatRequest(secret.getRoomId(), false)).getError());
        assertEquals(ErrorCode.VALIDATION_FAILED, call(2, MessageType.CHAT_LEAVE_SECRET, "nope").getError());
    }

    /** OPEN -> FUNDED -> BOUGHT, the only path the repository allows, inside one transaction. */
    private boolean markBought() {
        return tx.inTransaction(() -> {
            wishItems.markFunded(ITEM);
            return wishItems.markBought(ITEM);
        });
    }

    /** Who a live push for something user "actor" did in the room would go to. */
    private List<Integer> recipientsOf(int actor, int roomId) {
        return tx.inTransaction(() -> RoomRecipients.otherThan(actor, rooms.findById(roomId).get(), rooms, guard));
    }

    private ChatRoom join(int userId) {
        Response joined = call(userId, MessageType.CHAT_JOIN_SECRET, new JoinSecretChatRequest(ITEM));
        assertTrue(joined.isSuccess(), String.valueOf(joined));
        return (ChatRoom) joined.getPayload();
    }

    private void send(int userId, int roomId, String body) {
        Response sent = call(userId, MessageType.CHAT_SEND_MESSAGE, new SendMessageRequest(roomId, body));
        assertTrue(sent.isSuccess(), String.valueOf(sent));
    }

    @SuppressWarnings("unchecked")
    private List<ChatMessage> listed(int userId, int roomId) {
        Response listed = call(userId, MessageType.CHAT_LIST_MESSAGES, new ListMessagesRequest(roomId, null));
        assertTrue(listed.isSuccess(), String.valueOf(listed));
        return (List<ChatMessage>) listed.getPayload();
    }

    private Response call(int userId, MessageType type, Serializable payload) {
        return dispatcher.dispatch(Request.of(type, payload), TestSessions.signedIn(userId, dispatcher, sessions));
    }
}
