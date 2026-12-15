package iwish.server.features.friends;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import iwish.common.friends.FriendUserRequest;
import iwish.common.friends.SendFriendRequest;
import iwish.common.protocol.ErrorCode;
import iwish.common.protocol.MessageType;
import iwish.common.protocol.Request;
import iwish.common.protocol.Response;
import iwish.server.core.db.Database;
import iwish.server.core.db.TransactionRunner;
import iwish.server.core.net.RequestDispatcher;
import iwish.server.core.net.SessionRegistry;
import iwish.server.features.contribution.ContributionModule;
import iwish.server.features.friends.domain.FriendsError;
import iwish.server.features.notification.NotificationModule;
import java.io.Serializable;
import java.nio.file.Path;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FriendRequestRulesTest {
    private static final int NADA = 3;
    private static final int ESLAM = 4;
    private static final int MARIAM = 5;

    @TempDir
    Path tempDir;

    private Database database;
    private TransactionRunner tx;
    private RequestDispatcher dispatcher;
    private SessionRegistry sessions;

    @BeforeEach
    void setUp() {
        database = new Database(tempDir.resolve("friends-test-db"));
        database.initialize();
        tx = new TransactionRunner(database);
        sessions = new SessionRegistry();
        dispatcher = new RequestDispatcher();
        NotificationModule notifications = new NotificationModule(tx, sessions);
        new FriendsModule(tx, sessions, notifications.getApi(),
                ContributionModule.refundApi(tx, notifications.getApi())).register(dispatcher);
    }

    @AfterEach
    void tearDown() {
        database.shutdown();
    }

    @Test
    void sendRequest_otherPersonAlreadyAsked_becomesFriends() {
        // Seed: Eslam already sent Mariam a pending request.
        Response response = call(MARIAM, MessageType.FRIENDS_SEND_REQUEST, new SendFriendRequest("eslam@iwish.com"));

        assertTrue(response.isSuccess(), String.valueOf(response));
        assertEquals(Boolean.TRUE, response.getPayload());
        assertEquals("ACCEPTED", status(MARIAM, ESLAM));
        assertEquals(1, count("SELECT COUNT(*) FROM NOTIFICATIONS WHERE RECIPIENT_ID = ? AND TYPE = 'FRIEND_ACCEPTED'", ESLAM));
    }

    @Test
    void sendRequest_newPair_staysPendingWithNoPayload() {
        Response response = call(NADA, MessageType.FRIENDS_SEND_REQUEST, new SendFriendRequest("eslam@iwish.com"));

        assertTrue(response.isSuccess(), String.valueOf(response));
        assertNull(response.getPayload());
        assertEquals("PENDING", status(NADA, ESLAM));
    }

    @Test
    void sendRequest_afterBeingDeclined_isRefusedWithoutNewNotification() {
        call(NADA, MessageType.FRIENDS_SEND_REQUEST, new SendFriendRequest("eslam@iwish.com"));
        assertTrue(call(ESLAM, MessageType.FRIENDS_DECLINE, new FriendUserRequest(NADA)).isSuccess());
        long noticesBefore = requestNotices(ESLAM);

        Response again = call(NADA, MessageType.FRIENDS_SEND_REQUEST, new SendFriendRequest("eslam@iwish.com"));

        assertFalse(again.isSuccess());
        assertEquals(ErrorCode.ALREADY_EXISTS, again.getError());
        assertEquals(FriendsError.REQUEST_DECLINED.message(), again.getMessage());
        assertEquals("DECLINED", status(NADA, ESLAM));
        assertEquals(noticesBefore, requestNotices(ESLAM));
    }

    @Test
    void sendRequest_personWhoDeclinedCanStillAsk() {
        call(NADA, MessageType.FRIENDS_SEND_REQUEST, new SendFriendRequest("eslam@iwish.com"));
        call(ESLAM, MessageType.FRIENDS_DECLINE, new FriendUserRequest(NADA));

        Response response = call(ESLAM, MessageType.FRIENDS_SEND_REQUEST, new SendFriendRequest("nada@iwish.com"));

        assertTrue(response.isSuccess(), String.valueOf(response));
        assertEquals("PENDING", status(NADA, ESLAM));
        assertTrue(call(NADA, MessageType.FRIENDS_ACCEPT, new FriendUserRequest(ESLAM)).isSuccess());
    }

    private Response call(int userId, MessageType type, Serializable payload) {
        return dispatcher.dispatch(Request.of(type, payload), TestSessions.signedIn(userId, dispatcher, sessions));
    }

    private long requestNotices(int userId) {
        return count("SELECT COUNT(*) FROM NOTIFICATIONS WHERE RECIPIENT_ID = ? AND TYPE = 'FRIEND_REQUEST'", userId);
    }

    private String status(int a, int b) {
        return tx.withConnection(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT STATUS FROM FRIENDSHIPS WHERE USER_LOW_ID = ? AND USER_HIGH_ID = ?")) {
                statement.setInt(1, Math.min(a, b));
                statement.setInt(2, Math.max(a, b));
                try (ResultSet row = statement.executeQuery()) {
                    return row.next() ? row.getString(1) : null;
                }
            }
        });
    }

    private long count(String sql, int userId) {
        return tx.withConnection(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setInt(1, userId);
                try (ResultSet row = statement.executeQuery()) {
                    return row.next() ? row.getLong(1) : 0L;
                }
            }
        });
    }
}
