package iwish.server.features.chat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import iwish.common.chat.ChatMessage;
import iwish.common.chat.ChatRoom;
import iwish.common.chat.ChatRoomSummary;
import iwish.common.chat.DeleteChatRequest;
import iwish.common.chat.DeleteMessageRequest;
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

class DeleteChatFeatureTest {
    @TempDir
    Path tempDir;

    private Database database;
    private RequestDispatcher dispatcher;
    private SessionRegistry sessions;

    @BeforeEach
    void setUp() {
        database = new Database(tempDir.resolve("delete-chat-test-db"));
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
    void deleteMessage_ownMessage_staysListedAsDeletedWithoutItsText() {
        int roomId = openRoom();
        long id = send(2, roomId, "secret words");

        assertTrue(call(2, MessageType.CHAT_DELETE_MESSAGE, new DeleteMessageRequest(roomId, id)).isSuccess());

        for (int viewer : new int[] {2, 3}) {
            ChatMessage message = byId(viewer, roomId, id);
            assertTrue(message.isDeleted());
            assertEquals("", message.getBody());
        }
    }

    @Test
    void deleteMessage_someoneElsesMessage_refusedAndKept() {
        int roomId = openRoom();
        long id = send(2, roomId, "mine");

        Response refused = call(3, MessageType.CHAT_DELETE_MESSAGE, new DeleteMessageRequest(roomId, id));

        assertEquals(ErrorCode.NOT_FOUND, refused.getError());
        assertFalse(byId(2, roomId, id).isDeleted());
    }

    @Test
    void deleteMessage_twiceOrUnknownOrOutsider_refused() {
        int roomId = openRoom();
        long id = send(2, roomId, "once");
        assertTrue(call(2, MessageType.CHAT_DELETE_MESSAGE, new DeleteMessageRequest(roomId, id)).isSuccess());

        assertEquals(ErrorCode.NOT_FOUND, call(2, MessageType.CHAT_DELETE_MESSAGE, new DeleteMessageRequest(roomId, id)).getError());
        assertEquals(ErrorCode.NOT_FOUND, call(2, MessageType.CHAT_DELETE_MESSAGE, new DeleteMessageRequest(roomId, 99999)).getError());
        assertEquals(ErrorCode.NOT_FOUND, call(4, MessageType.CHAT_DELETE_MESSAGE, new DeleteMessageRequest(roomId, id)).getError());
        assertEquals(ErrorCode.VALIDATION_FAILED, call(2, MessageType.CHAT_DELETE_MESSAGE, "nope").getError());
    }

    @Test
    void deleteChat_clearsOnlyForTheRequestingUser() {
        int roomId = openRoom();
        int seededForThree = listed(3, roomId).size(); // the seed already has messages in this room
        send(2, roomId, "one");
        send(3, roomId, "two");

        assertTrue(call(2, MessageType.CHAT_DELETE_CHAT, new DeleteChatRequest(roomId)).isSuccess());

        assertTrue(listed(2, roomId).isEmpty());
        assertEquals(seededForThree + 2, listed(3, roomId).size());
    }

    @Test
    void deleteChat_newMessagesAfterwardsAreShownAndUnreadIsZero() {
        int roomId = openRoom();
        send(3, roomId, "old");
        pause();
        call(2, MessageType.CHAT_DELETE_CHAT, new DeleteChatRequest(roomId));
        assertEquals(0, unreadFor(2, roomId));

        pause();
        send(3, roomId, "new");

        List<ChatMessage> after = listed(2, roomId);
        assertEquals(1, after.size());
        assertEquals("new", after.get(0).getBody());
        assertEquals(1, unreadFor(2, roomId));
    }

    @Test
    void deleteChat_emptyRoomWorks_outsiderRefused_malformedRefused() {
        int roomId = openRoom();

        assertTrue(call(2, MessageType.CHAT_DELETE_CHAT, new DeleteChatRequest(roomId)).isSuccess());
        assertEquals(ErrorCode.NOT_FOUND, call(4, MessageType.CHAT_DELETE_CHAT, new DeleteChatRequest(roomId)).getError());
        assertEquals(ErrorCode.VALIDATION_FAILED, call(2, MessageType.CHAT_DELETE_CHAT, "nope").getError());
    }

    /** The unread query compares timestamps, so keep the events a few milliseconds apart. */
    private static void pause() {
        try {
            Thread.sleep(25);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private int openRoom() {
        return ((ChatRoom) call(2, MessageType.CHAT_OPEN_DIRECT, new OpenDirectChatRequest(3)).getPayload()).getRoomId();
    }

    private long send(int userId, int roomId, String body) {
        Response sent = call(userId, MessageType.CHAT_SEND_MESSAGE, new SendMessageRequest(roomId, body));
        assertTrue(sent.isSuccess(), String.valueOf(sent));
        return ((ChatMessage) sent.getPayload()).getMessageId();
    }

    @SuppressWarnings("unchecked")
    private List<ChatMessage> listed(int userId, int roomId) {
        Response listed = call(userId, MessageType.CHAT_LIST_MESSAGES, new ListMessagesRequest(roomId, null));
        assertTrue(listed.isSuccess(), String.valueOf(listed));
        return (List<ChatMessage>) listed.getPayload();
    }

    /** The seeded chat between users 2 and 3 already holds messages, so look a message up by its id. */
    private ChatMessage byId(int userId, int roomId, long messageId) {
        for (ChatMessage message : listed(userId, roomId)) {
            if (message.getMessageId() == messageId) {
                return message;
            }
        }
        throw new AssertionError("message " + messageId + " not listed");
    }

    private int unreadFor(int userId, int roomId) {
        Response response = call(userId, MessageType.CHAT_LIST_ROOMS, null);
        for (Object item : (List<?>) response.getPayload()) {
            ChatRoomSummary summary = (ChatRoomSummary) item;
            if (summary.getRoomId() == roomId) {
                return summary.getUnreadCount();
            }
        }
        throw new AssertionError("room " + roomId + " not listed");
    }

    private Response call(int userId, MessageType type, Serializable payload) {
        return dispatcher.dispatch(Request.of(type, payload), TestSessions.signedIn(userId, dispatcher, sessions));
    }
}
