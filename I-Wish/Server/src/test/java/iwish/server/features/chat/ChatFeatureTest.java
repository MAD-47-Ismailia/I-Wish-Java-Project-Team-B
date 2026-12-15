package iwish.server.features.chat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import iwish.common.chat.ChatMessage;
import iwish.common.chat.ChatRoom;
import iwish.common.chat.ChatRoomSummary;
import iwish.common.chat.ChatRoomType;
import iwish.common.chat.JoinSecretChatRequest;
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

class ChatFeatureTest {
    @TempDir
    Path tempDir;

    private Database database;
    private RequestDispatcher dispatcher;
    private SessionRegistry sessions;

    @BeforeEach
    void setUp() {
        database = new Database(tempDir.resolve("chat-test-db"));
        database.initialize();
        TransactionRunner tx = new TransactionRunner(database);
        TransactionConnection connections = new TransactionConnection(tx);
        sessions = new SessionRegistry();
        dispatcher = new RequestDispatcher();
        new ChatModule(tx, sessions,
                new FriendsApiImpl(new JdbcFriendshipRepository(connections)),
                new WishlistApiImpl(new JdbcWishItemRepository(connections))).register(dispatcher);
    }

    @AfterEach
    void tearDown() {
        database.shutdown();
    }

    @Test
    void openDirect_sameRoomFromBothSides() {
        Response first = call(3, MessageType.CHAT_OPEN_DIRECT, new OpenDirectChatRequest(5));
        Response second = call(5, MessageType.CHAT_OPEN_DIRECT, new OpenDirectChatRequest(3));

        assertTrue(first.isSuccess(), String.valueOf(first));
        ChatRoom a = (ChatRoom) first.getPayload();
        ChatRoom b = (ChatRoom) second.getPayload();
        assertEquals(a.getRoomId(), b.getRoomId());
        assertEquals(ChatRoomType.DIRECT, a.getType());
        assertEquals(Integer.valueOf(5), a.getOtherUserId());
        assertEquals(Integer.valueOf(3), b.getOtherUserId());
    }

    @Test
    void openDirect_notFriendsOrSelf_refused() {
        assertEquals(ErrorCode.NOT_FRIENDS, call(3, MessageType.CHAT_OPEN_DIRECT, new OpenDirectChatRequest(4)).getError());
        assertEquals(ErrorCode.VALIDATION_FAILED, call(3, MessageType.CHAT_OPEN_DIRECT, new OpenDirectChatRequest(3)).getError());
    }

    @Test
    void sendThenList_returnsMessagesOldestFirst() {
        int roomId = ((ChatRoom) call(2, MessageType.CHAT_OPEN_DIRECT, new OpenDirectChatRequest(3)).getPayload()).getRoomId();

        Response sent1 = call(2, MessageType.CHAT_SEND_MESSAGE, new SendMessageRequest(roomId, "  hi  "));
        call(3, MessageType.CHAT_SEND_MESSAGE, new SendMessageRequest(roomId, "hello"));
        Response listed = call(3, MessageType.CHAT_LIST_MESSAGES, new ListMessagesRequest(roomId, null));

        assertTrue(sent1.isSuccess(), String.valueOf(sent1));
        assertEquals("hi", ((ChatMessage) sent1.getPayload()).getBody());
        @SuppressWarnings("unchecked")
        List<ChatMessage> page = (List<ChatMessage>) listed.getPayload();
        int last = page.size() - 1;
        assertEquals("hi", page.get(last - 1).getBody());
        assertEquals("hello", page.get(last).getBody());
    }

    @Test
    void send_blankOrOutsider_refused() {
        int roomId = ((ChatRoom) call(2, MessageType.CHAT_OPEN_DIRECT, new OpenDirectChatRequest(3)).getPayload()).getRoomId();

        assertEquals(ErrorCode.VALIDATION_FAILED, call(2, MessageType.CHAT_SEND_MESSAGE, new SendMessageRequest(roomId, "   ")).getError());
        assertEquals(ErrorCode.NOT_FOUND, call(4, MessageType.CHAT_SEND_MESSAGE, new SendMessageRequest(roomId, "x")).getError());
        assertEquals(ErrorCode.NOT_FOUND, call(4, MessageType.CHAT_LIST_MESSAGES, new ListMessagesRequest(roomId, null)).getError());
    }

    @Test
    void secretChat_friendsJoin_ownerNeverSeesIt() {
        Response joined = call(2, MessageType.CHAT_JOIN_SECRET, new JoinSecretChatRequest(3));
        assertTrue(joined.isSuccess(), String.valueOf(joined));
        ChatRoom room = (ChatRoom) joined.getPayload();
        assertEquals(ChatRoomType.GIFT_SECRET, room.getType());
        assertEquals(Integer.valueOf(3), room.getWishItemId());

        Response joinedAgain = call(5, MessageType.CHAT_JOIN_SECRET, new JoinSecretChatRequest(3));
        assertEquals(room.getRoomId(), ((ChatRoom) joinedAgain.getPayload()).getRoomId());
        assertTrue(call(5, MessageType.CHAT_SEND_MESSAGE, new SendMessageRequest(room.getRoomId(), "split it?")).isSuccess());

        assertEquals(ErrorCode.NOT_FOUND, call(3, MessageType.CHAT_JOIN_SECRET, new JoinSecretChatRequest(3)).getError());
        assertEquals(ErrorCode.NOT_FOUND, call(3, MessageType.CHAT_LIST_MESSAGES, new ListMessagesRequest(room.getRoomId(), null)).getError());
        assertEquals(ErrorCode.NOT_FOUND, call(2, MessageType.CHAT_JOIN_SECRET, new JoinSecretChatRequest(999)).getError());
    }

    @Test
    void openDirect_includesBothMemberNames() {
        ChatRoom room = (ChatRoom) call(2, MessageType.CHAT_OPEN_DIRECT, new OpenDirectChatRequest(3)).getPayload();

        assertEquals(2, room.getMemberNames().size());
        assertEquals("Abdelrahman Alfawakhry", room.getMemberNames().get(2));
        assertEquals("Nada Amr", room.getMemberNames().get(3));
    }

    @Test
    void secretChat_namesListJoinedMembersOnly() {
        ChatRoom first = (ChatRoom) call(2, MessageType.CHAT_JOIN_SECRET, new JoinSecretChatRequest(3)).getPayload();
        assertEquals(1, first.getMemberNames().size());
        assertEquals("Abdelrahman Alfawakhry", first.getMemberNames().get(2));

        ChatRoom second = (ChatRoom) call(5, MessageType.CHAT_JOIN_SECRET, new JoinSecretChatRequest(3)).getPayload();
        assertEquals(2, second.getMemberNames().size());
        assertEquals("Mariam Farouk", second.getMemberNames().get(5));
        assertTrue(!second.getMemberNames().containsKey(3), "the wish owner is never a member");
    }

    @Test
    void listRooms_countsUnreadFromOtherPersonUntilMarkedRead() {
        int roomId = ((ChatRoom) call(2, MessageType.CHAT_OPEN_DIRECT, new OpenDirectChatRequest(3)).getPayload()).getRoomId();
        int seeded = summaryFor(3, roomId).getUnreadCount();
        int seededForSender = summaryFor(2, roomId).getUnreadCount();
        call(2, MessageType.CHAT_SEND_MESSAGE, new SendMessageRequest(roomId, "one"));
        call(2, MessageType.CHAT_SEND_MESSAGE, new SendMessageRequest(roomId, "two"));

        ChatRoomSummary forReceiver = summaryFor(3, roomId);
        assertEquals(seeded + 2, forReceiver.getUnreadCount());
        assertEquals(2, forReceiver.getOtherUserId());
        assertEquals(seededForSender, summaryFor(2, roomId).getUnreadCount());

        assertTrue(call(3, MessageType.CHAT_MARK_READ, Integer.valueOf(roomId)).isSuccess());
        assertEquals(0, summaryFor(3, roomId).getUnreadCount());

        call(2, MessageType.CHAT_SEND_MESSAGE, new SendMessageRequest(roomId, "three"));
        assertEquals(1, summaryFor(3, roomId).getUnreadCount());
    }

    @Test
    void listRooms_onlineFollowsSessionRegistry() {
        int roomId = ((ChatRoom) call(2, MessageType.CHAT_OPEN_DIRECT, new OpenDirectChatRequest(3)).getPayload()).getRoomId();
        assertTrue(!summaryFor(2, roomId).isOnline());

        sessions.register(3, TestSessions.signedIn(3, dispatcher, sessions));
        assertTrue(summaryFor(2, roomId).isOnline());

        sessions.remove(3);
        assertTrue(!summaryFor(2, roomId).isOnline());
    }

    @Test
    void markRead_outsiderOrMalformed_refused() {
        int roomId = ((ChatRoom) call(2, MessageType.CHAT_OPEN_DIRECT, new OpenDirectChatRequest(3)).getPayload()).getRoomId();

        assertEquals(ErrorCode.NOT_FOUND, call(4, MessageType.CHAT_MARK_READ, Integer.valueOf(roomId)).getError());
        assertEquals(ErrorCode.VALIDATION_FAILED, call(2, MessageType.CHAT_MARK_READ, "x").getError());
    }

    @SuppressWarnings("unchecked")
    private ChatRoomSummary summaryFor(int userId, int roomId) {
        Response response = call(userId, MessageType.CHAT_LIST_ROOMS, null);
        assertTrue(response.isSuccess(), String.valueOf(response));
        for (ChatRoomSummary summary : (List<ChatRoomSummary>) response.getPayload()) {
            if (summary.getRoomId() == roomId) {
                return summary;
            }
        }
        throw new AssertionError("room " + roomId + " not listed");
    }

    @Test
    void malformedPayload_validationFailed() {
        assertEquals(ErrorCode.VALIDATION_FAILED, call(2, MessageType.CHAT_SEND_MESSAGE, "not a request").getError());
    }

    private Response call(int userId, MessageType type, Serializable payload) {
        return dispatcher.dispatch(Request.of(type, payload), TestSessions.signedIn(userId, dispatcher, sessions));
    }
}
