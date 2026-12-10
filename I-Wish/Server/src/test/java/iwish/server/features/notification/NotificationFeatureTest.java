package iwish.server.features.notification;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import iwish.common.notification.MarkReadRequest;
import iwish.common.notification.Notification;
import iwish.common.protocol.ErrorCode;
import iwish.common.protocol.MessageType;
import iwish.common.protocol.Request;
import iwish.common.protocol.Response;
import iwish.server.core.db.Database;
import iwish.server.core.db.TransactionRunner;
import iwish.server.core.net.RequestDispatcher;
import iwish.server.core.net.SessionRegistry;
import iwish.server.features.notification.api.NotificationApi;
import java.io.Serializable;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Notifications end to end on a real Derby database (Mariam's schema and seed). */
class NotificationFeatureTest {

    @TempDir
    Path tempDir;

    private Database database;
    private TransactionRunner tx;
    private RequestDispatcher dispatcher;
    private SessionRegistry sessions;
    private NotificationApi api;

    @BeforeEach
    void setUp() {
        database = new Database(tempDir.resolve("notification-test-db"));
        database.initialize();
        tx = new TransactionRunner(database);
        sessions = new SessionRegistry();
        dispatcher = new RequestDispatcher();
        NotificationModule module = new NotificationModule(tx);
        module.register(dispatcher);
        api = module.getApi();
    }

    @AfterEach
    void tearDown() {
        database.shutdown();
    }

    @Test
    void savedNotices_listedNewestFirst_onlyForRecipient() {
        int friendshipId = queryInt("SELECT MIN(FRIENDSHIP_ID) FROM FRIENDSHIPS");
        int before = list(1).size();
        int othersBefore = list(2).size();
        api.saveFriendRequest(1, friendshipId, "Abdelrahman");
        api.saveContributionRefunded(1, 0, "Smart Watch");

        List<Notification> forAdmin = list(1);
        assertEquals(before + 2, forAdmin.size());
        assertEquals("CONTRIBUTION_REFUNDED", forAdmin.get(0).getType());
        assertEquals("FRIEND_REQUEST", forAdmin.get(1).getType());
        assertFalse(forAdmin.get(0).isRead());
        assertEquals(othersBefore, list(2).size());
    }

    @Test
    void giftCompleted_savedOnlyOnce() {
        int completionId = queryInt("SELECT MIN(COMPLETION_ID) FROM GIFT_COMPLETIONS");
        int before = list(1).size();
        api.saveGiftCompleted(1, completionId, "Coffee Maker");
        api.saveGiftCompleted(1, completionId, "Coffee Maker");

        assertEquals(before + 1, list(1).size());
    }

    /** The notification joins the caller's transaction: if the caller fails, the notification is rolled back too. */
    @Test
    void savedInsideCallerTransaction_rolledBackWithIt() {
        int before = list(1).size();

        try {
            tx.inTransaction(new SaveThenFail());
            fail("expected the transaction to fail");
        } catch (IllegalStateException expected) {
            // the caller's failure must undo the notification too
        }

        assertEquals(before, list(1).size());
    }

    @Test
    void markRead_oneThenAll() {
        call(1, MessageType.NOTIFICATION_MARK_READ, new MarkReadRequest(0, true));
        api.saveContributionRefunded(1, 0, "Smart Watch");
        api.saveContributionRefunded(1, 0, "Desk Lamp");
        long newestId = list(1).get(0).getNotificationId();

        assertEquals(0, call(2, MessageType.NOTIFICATION_MARK_READ, new MarkReadRequest(newestId, false)).getPayload());
        assertEquals(1, call(1, MessageType.NOTIFICATION_MARK_READ, new MarkReadRequest(newestId, false)).getPayload());
        assertEquals(1, call(1, MessageType.NOTIFICATION_MARK_READ, new MarkReadRequest(0, true)).getPayload());
        assertTrue(list(1).get(1).isRead());
        assertEquals(ErrorCode.VALIDATION_FAILED,
                call(1, MessageType.NOTIFICATION_MARK_READ, new MarkReadRequest(0, false)).getError());
    }

    @SuppressWarnings("unchecked")
    private List<Notification> list(int userId) {
        Response response = call(userId, MessageType.NOTIFICATION_LIST, null);
        assertTrue(response.isSuccess(), String.valueOf(response));
        return (List<Notification>) response.getPayload();
    }

    private Response call(int userId, MessageType type, Serializable payload) {
        return dispatcher.dispatch(Request.of(type, payload), TestSessions.signedIn(userId, dispatcher, sessions));
    }

    private int queryInt(String sql) {
        return tx.withConnection(new QueryInt(sql));
    }

    /** Saves a notification, then fails, like a feature whose later step throws. */
    private class SaveThenFail implements Runnable {
        @Override
        public void run() {
            api.saveContributionRefunded(1, 0, "Rolled back");
            throw new IllegalStateException("simulated failure after saving the notification");
        }
    }

    private static class QueryInt implements TransactionRunner.SqlWork<Integer> {
        private final String sql;

        QueryInt(String sql) {
            this.sql = sql;
        }

        @Override
        public Integer execute(Connection connection) throws SQLException {
            try (Statement st = connection.createStatement(); ResultSet rs = st.executeQuery(sql)) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }
}
