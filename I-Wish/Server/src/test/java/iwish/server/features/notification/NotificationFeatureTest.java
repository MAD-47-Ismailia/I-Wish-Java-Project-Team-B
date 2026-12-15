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
import iwish.server.features.notification.domain.NotificationPublisher;
import java.io.Serializable;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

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

    @Test
    void savedInsideCallerTransaction_rolledBackWithIt() {
        int before = list(1).size();

        try {
            tx.inTransaction(new SaveThenFail());
            fail("expected the transaction to fail");
        } catch (IllegalStateException expected) {
        }

        assertEquals(before, list(1).size());
    }

    @Test
    void markRead_oneThenAll() {
        call(1, MessageType.NOTIFICATION_MARK_READ, new MarkReadRequest(0, true));
        api.saveContributionRefunded(1, 0, "Smart Watch");
        api.saveContributionRefunded(1, 0, "Desk Lamp");
        long newestId = list(1).get(0).getNotificationId();

        assertEquals(ErrorCode.NOT_FOUND,
                call(2, MessageType.NOTIFICATION_MARK_READ, new MarkReadRequest(newestId, false)).getError());
        assertFalse(list(1).get(0).isRead());
        assertEquals(ErrorCode.NOT_FOUND,
                call(1, MessageType.NOTIFICATION_MARK_READ, new MarkReadRequest(newestId + 100000, false)).getError());
        assertEquals(1, call(1, MessageType.NOTIFICATION_MARK_READ, new MarkReadRequest(newestId, false)).getPayload());
        assertEquals(0, call(1, MessageType.NOTIFICATION_MARK_READ, new MarkReadRequest(newestId, false)).getPayload());
        assertEquals(1, call(1, MessageType.NOTIFICATION_MARK_READ, new MarkReadRequest(0, true)).getPayload());
        assertTrue(list(1).get(1).isRead());
        assertEquals(ErrorCode.VALIDATION_FAILED,
                call(1, MessageType.NOTIFICATION_MARK_READ, new MarkReadRequest(0, false)).getError());
    }

    @Test
    void savedNotice_pushedLiveToRecipient() {
        RecordingPublisher publisher = new RecordingPublisher();
        NotificationApi liveApi = new NotificationModule(tx, publisher).getApi();
        int friendshipId = queryInt("SELECT MIN(FRIENDSHIP_ID) FROM FRIENDSHIPS");

        liveApi.saveFriendAccepted(2, friendshipId, "Nada");

        assertEquals(1, publisher.pushed.size());
        assertEquals(Integer.valueOf(2), publisher.recipients.get(0));
        Notification pushed = publisher.pushed.get(0);
        assertEquals("FRIEND_ACCEPTED", pushed.getType());
        assertEquals("Nada accepted your friend request", pushed.getMessage());
        assertFalse(pushed.isRead());
        assertEquals(Long.valueOf(friendshipId), pushed.getRelatedId());
        assertEquals(list(2).get(0).getNotificationId(), pushed.getNotificationId());
    }

    @Test
    void giftCompleted_pushedOnlyOnce() {
        RecordingPublisher publisher = new RecordingPublisher();
        NotificationApi liveApi = new NotificationModule(tx, publisher).getApi();
        int completionId = queryInt("SELECT MIN(COMPLETION_ID) FROM GIFT_COMPLETIONS");
        int before = list(1).size();

        liveApi.saveGiftCompleted(1, completionId, "Coffee Maker");
        liveApi.saveGiftCompleted(1, completionId, "Coffee Maker");

        assertEquals(1, list(1).size() - before);
        assertEquals(1, publisher.pushed.size());
    }

    @Test
    void relatedId_isFriendshipOrCompletion_nullForRefund() {
        int friendshipId = queryInt("SELECT MIN(FRIENDSHIP_ID) FROM FRIENDSHIPS");
        int completionId = queryInt("SELECT MIN(COMPLETION_ID) FROM GIFT_COMPLETIONS");

        api.saveFriendRequest(1, friendshipId, "Abdelrahman");
        assertEquals(Long.valueOf(friendshipId), list(1).get(0).getRelatedId());

        api.saveGiftCompleted(2, completionId, "Coffee Maker");
        assertEquals(Long.valueOf(completionId), list(2).get(0).getRelatedId());

        api.saveContributionRefunded(1, 0, "Smart Watch");
        assertEquals(null, list(1).get(0).getRelatedId());
    }

    @Test
    void moduleWithoutSessions_pushesNothing() {
        api.saveContributionRefunded(1, 0, "Smart Watch");
        assertEquals("CONTRIBUTION_REFUNDED", list(1).get(0).getType());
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

    private static class RecordingPublisher implements NotificationPublisher {
        private final List<Integer> recipients = new ArrayList<>();
        private final List<Notification> pushed = new ArrayList<>();

        @Override
        public void publish(int recipientId, Notification notification) {
            recipients.add(recipientId);
            pushed.add(notification);
        }
    }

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
