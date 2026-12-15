package iwish.server.features.refund;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import iwish.common.contribution.ContributeRequest;
import iwish.common.friends.FriendUserRequest;
import iwish.common.protocol.ErrorCode;
import iwish.common.protocol.MessageType;
import iwish.common.protocol.Request;
import iwish.common.protocol.Response;
import iwish.common.wishlist.DeleteWishItemRequest;
import iwish.common.wishlist.MyWishItem;
import iwish.server.core.db.Database;
import iwish.server.core.db.TransactionConnection;
import iwish.server.core.db.TransactionRunner;
import iwish.server.core.net.RequestDispatcher;
import iwish.server.core.net.SessionRegistry;
import iwish.server.features.contribution.ContributionModule;
import iwish.server.features.contribution.api.RefundApi;
import iwish.server.features.friends.FriendsModule;
import iwish.server.features.friends.application.FriendsApiImpl;
import iwish.server.features.friends.api.FriendsApi;
import iwish.server.features.friends.data.JdbcFriendshipRepository;
import iwish.server.features.notification.NotificationModule;
import iwish.server.features.wishlist.WishlistModule;
import java.io.Serializable;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class RefundFeatureTest {
    private static final int ABDELRAHMAN = 2;
    private static final int NADA = 3;
    private static final int ESLAM = 4;
    private static final int MARIAM = 5;

    private static final int HEADPHONES = 1;
    private static final int SMART_WATCH = 4;
    private static final int COFFEE_MAKER = 7;
    private static final int POWER_BANK = 8;

    @TempDir
    Path tempDir;

    private Database database;
    private TransactionRunner tx;
    private RequestDispatcher dispatcher;
    private SessionRegistry sessions;

    @BeforeEach
    void setUp() {
        database = new Database(tempDir.resolve("refund-test-db"));
        database.initialize();
        tx = new TransactionRunner(database);
        sessions = new SessionRegistry();
        dispatcher = new RequestDispatcher();
        FriendsApi friendsApi = new FriendsApiImpl(new JdbcFriendshipRepository(new TransactionConnection(tx)));
        NotificationModule notifications = new NotificationModule(tx, sessions);
        RefundApi refunds = ContributionModule.refundApi(tx, notifications.getApi());
        new WishlistModule(tx, friendsApi, refunds).register(dispatcher);
        new FriendsModule(tx, sessions, notifications.getApi(), refunds).register(dispatcher);
        new ContributionModule(tx, friendsApi, notifications.getApi()).register(dispatcher);
    }

    @AfterEach
    void tearDown() {
        database.shutdown();
    }

    @Test
    void deleteOpenItem_refundsEveryContributorAndNeverTellsTheOwner() {
        long ownerNoticesBefore = refundNotices(ABDELRAHMAN);
        long mariamBefore = refundNotices(MARIAM);
        long nadaBefore = refundNotices(NADA);

        Response response = call(ABDELRAHMAN, MessageType.WISHLIST_DELETE_ITEM, new DeleteWishItemRequest(HEADPHONES));

        assertTrue(response.isSuccess(), String.valueOf(response));
        assertEquals(0, count("SELECT COUNT(*) FROM wish_items WHERE wish_item_id = ?", HEADPHONES));
        assertEquals(0, count("SELECT COUNT(*) FROM CONTRIBUTIONS WHERE WISH_ITEM_ID = ?", HEADPHONES));
        assertEquals(0, count("SELECT COUNT(*) FROM chat_rooms WHERE wish_item_id = ?", HEADPHONES));
        assertEquals(mariamBefore + 1, refundNotices(MARIAM));
        assertEquals(nadaBefore + 1, refundNotices(NADA));
        assertEquals(ownerNoticesBefore, refundNotices(ABDELRAHMAN));
        assertEquals(1, count("SELECT COUNT(*) FROM NOTIFICATIONS WHERE RECIPIENT_ID = ? AND TYPE = 'CONTRIBUTION_REFUNDED'"
                + " AND MESSAGE LIKE '%Wireless Headphones%'", MARIAM));
    }

    @Test
    void deleteFundedItem_removesCompletionAndVideoAndRefundsContributors() {
        assertTrue(call(MARIAM, MessageType.CONTRIBUTION_CREATE,
                new ContributeRequest(SMART_WATCH, new BigDecimal("4000.00"))).isSuccess());
        assertEquals("FUNDED", status(SMART_WATCH));
        long completionId = count("SELECT COMPLETION_ID FROM GIFT_COMPLETIONS WHERE WISH_ITEM_ID = ?", SMART_WATCH);
        execute("INSERT INTO GIFT_VIDEOS (COMPLETION_ID, UPLOADED_BY, FILE_PATH, SIZE_BYTES) VALUES (?, ?, 'uploads/x.mp4', 10)",
                completionId, MARIAM);
        long abdelBefore = refundNotices(ABDELRAHMAN);
        long mariamBefore = refundNotices(MARIAM);

        Response response = call(NADA, MessageType.WISHLIST_DELETE_ITEM, new DeleteWishItemRequest(SMART_WATCH));

        assertTrue(response.isSuccess(), String.valueOf(response));
        assertEquals(0, count("SELECT COUNT(*) FROM wish_items WHERE wish_item_id = ?", SMART_WATCH));
        assertEquals(0, count("SELECT COUNT(*) FROM GIFT_COMPLETIONS WHERE WISH_ITEM_ID = ?", SMART_WATCH));
        assertEquals(0, count("SELECT COUNT(*) FROM GIFT_VIDEOS WHERE COMPLETION_ID = ?", completionId));
        assertEquals(abdelBefore + 1, refundNotices(ABDELRAHMAN));
        assertEquals(mariamBefore + 1, refundNotices(MARIAM));
        assertEquals(0, refundNotices(NADA));
    }

    @Test
    void deleteBoughtItem_isRejectedWithItemLockedAndNothingChanges() {
        long before = count("SELECT COUNT(*) FROM NOTIFICATIONS WHERE TYPE = 'CONTRIBUTION_REFUNDED'");

        Response response = call(MARIAM, MessageType.WISHLIST_DELETE_ITEM, new DeleteWishItemRequest(COFFEE_MAKER));

        assertFalse(response.isSuccess());
        assertEquals(ErrorCode.ITEM_LOCKED, response.getError());
        assertEquals(1, count("SELECT COUNT(*) FROM wish_items WHERE wish_item_id = ?", COFFEE_MAKER));
        assertEquals(2, count("SELECT COUNT(*) FROM CONTRIBUTIONS WHERE WISH_ITEM_ID = ?", COFFEE_MAKER));
        assertEquals(before, count("SELECT COUNT(*) FROM NOTIFICATIONS WHERE TYPE = 'CONTRIBUTION_REFUNDED'"));
    }

    @Test
    void deleteSomeoneElsesItem_isNotFoundAndRefundsNothing() {
        Response response = call(MARIAM, MessageType.WISHLIST_DELETE_ITEM, new DeleteWishItemRequest(HEADPHONES));

        assertEquals(ErrorCode.NOT_FOUND, response.getError());
        assertEquals(2, count("SELECT COUNT(*) FROM CONTRIBUTIONS WHERE WISH_ITEM_ID = ?", HEADPHONES));
        assertEquals(0, refundNotices(MARIAM));
    }

    @Test
    @SuppressWarnings("unchecked")
    void clearWishlist_refundsActiveItemsAndKeepsBoughtOnes() {
        Response abdelCleared = call(ABDELRAHMAN, MessageType.WISHLIST_CLEAR, null);
        assertTrue(abdelCleared.isSuccess(), String.valueOf(abdelCleared));
        assertEquals(2, (Integer) abdelCleared.getPayload());
        assertEquals(1, refundNotices(MARIAM));
        assertEquals(1, refundNotices(NADA));
        assertEquals(0, refundNotices(ABDELRAHMAN));

        Response mariamCleared = call(MARIAM, MessageType.WISHLIST_CLEAR, null);
        assertEquals(1, (Integer) mariamCleared.getPayload());
        List<MyWishItem> remaining = (List<MyWishItem>) call(MARIAM, MessageType.WISHLIST_LIST_MINE, null).getPayload();
        assertEquals(1, remaining.size());
        assertEquals(COFFEE_MAKER, remaining.get(0).getWishItemId());
        assertEquals("BOUGHT", remaining.get(0).getStatus());
        assertEquals(2, count("SELECT COUNT(*) FROM CONTRIBUTIONS WHERE WISH_ITEM_ID = ?", COFFEE_MAKER));
        assertEquals(0, count("SELECT COUNT(*) FROM wish_items WHERE wish_item_id = ?", POWER_BANK));
    }

    @Test
    void removeFriend_cancelsTheirContributionsAndKeepsTheOthers() {
        Response response = call(ABDELRAHMAN, MessageType.FRIENDS_REMOVE, new FriendUserRequest(MARIAM));

        assertTrue(response.isSuccess(), String.valueOf(response));
        assertEquals("REMOVED", friendshipStatus(ABDELRAHMAN, MARIAM));
        assertEquals(0, count("SELECT COUNT(*) FROM CONTRIBUTIONS WHERE WISH_ITEM_ID = ? AND CONTRIBUTOR_ID = ?",
                HEADPHONES, MARIAM));
        assertEquals(1, count("SELECT COUNT(*) FROM CONTRIBUTIONS WHERE WISH_ITEM_ID = ? AND CONTRIBUTOR_ID = ?",
                HEADPHONES, NADA));
        assertEquals(1, refundNotices(MARIAM));
        assertEquals(0, refundNotices(NADA));
        assertEquals(0, refundNotices(ABDELRAHMAN));
        assertEquals(1, count("SELECT COUNT(*) FROM chat_room_members m JOIN chat_rooms r ON r.chat_room_id = m.chat_room_id"
                + " WHERE r.wish_item_id = ? AND m.user_id = ? AND m.left_at IS NOT NULL", HEADPHONES, MARIAM));
        assertEquals(1, count("SELECT COUNT(*) FROM chat_room_members m JOIN chat_rooms r ON r.chat_room_id = m.chat_room_id"
                + " WHERE r.wish_item_id = ? AND m.user_id = ? AND m.left_at IS NULL", HEADPHONES, NADA));
    }

    @Test
    void removeFriend_leavesBoughtItemsUntouched() {
        Response response = call(ABDELRAHMAN, MessageType.FRIENDS_REMOVE, new FriendUserRequest(MARIAM));

        assertTrue(response.isSuccess(), String.valueOf(response));
        assertEquals(1, count("SELECT COUNT(*) FROM CONTRIBUTIONS WHERE WISH_ITEM_ID = ? AND CONTRIBUTOR_ID = ?",
                COFFEE_MAKER, ABDELRAHMAN));
        assertEquals("BOUGHT", status(COFFEE_MAKER));
        assertEquals(1, count("SELECT COUNT(*) FROM GIFT_COMPLETIONS WHERE WISH_ITEM_ID = ?", COFFEE_MAKER));
        assertEquals(0, refundNotices(ABDELRAHMAN));
    }

    @Test
    void removeFriend_worksBothWaysAndRevertsFundedItemToOpen() {
        assertTrue(call(MARIAM, MessageType.CONTRIBUTION_CREATE,
                new ContributeRequest(SMART_WATCH, new BigDecimal("4000.00"))).isSuccess());
        assertEquals("FUNDED", status(SMART_WATCH));
        long completionId = count("SELECT COMPLETION_ID FROM GIFT_COMPLETIONS WHERE WISH_ITEM_ID = ?", SMART_WATCH);
        execute("INSERT INTO GIFT_VIDEOS (COMPLETION_ID, UPLOADED_BY, FILE_PATH, SIZE_BYTES) VALUES (?, ?, 'uploads/x.mp4', 10)",
                completionId, MARIAM);

        Response response = call(NADA, MessageType.FRIENDS_REMOVE, new FriendUserRequest(ABDELRAHMAN));

        assertTrue(response.isSuccess(), String.valueOf(response));
        assertEquals("OPEN", status(SMART_WATCH));
        assertEquals(0, count("SELECT COUNT(*) FROM GIFT_COMPLETIONS WHERE WISH_ITEM_ID = ?", SMART_WATCH));
        assertEquals(0, count("SELECT COUNT(*) FROM GIFT_VIDEOS"
                + " WHERE COMPLETION_ID = ?", completionId));
        assertEquals(0, count("SELECT COUNT(*) FROM CONTRIBUTIONS WHERE WISH_ITEM_ID = ? AND CONTRIBUTOR_ID = ?",
                SMART_WATCH, ABDELRAHMAN));
        assertEquals(1, count("SELECT COUNT(*) FROM CONTRIBUTIONS WHERE WISH_ITEM_ID = ? AND CONTRIBUTOR_ID = ?",
                SMART_WATCH, MARIAM));
        assertEquals(0, count("SELECT COUNT(*) FROM CONTRIBUTIONS WHERE WISH_ITEM_ID = ? AND CONTRIBUTOR_ID = ?",
                HEADPHONES, NADA));
        assertEquals(1, refundNotices(ABDELRAHMAN));
        assertEquals(1, refundNotices(NADA));
        assertEquals(0, refundNotices(MARIAM));
    }

    @Test
    void removeFriend_withNothingContributed_changesNothingElse() {
        Response response = call(ABDELRAHMAN, MessageType.FRIENDS_REMOVE, new FriendUserRequest(ESLAM));

        assertTrue(response.isSuccess(), String.valueOf(response));
        assertEquals(0, refundNotices(ESLAM));
        assertEquals(0, refundNotices(ABDELRAHMAN));
        assertEquals(2, count("SELECT COUNT(*) FROM CONTRIBUTIONS WHERE WISH_ITEM_ID = ?", HEADPHONES));
    }

    @Test
    @SuppressWarnings("unchecked")
    void ownerNeverSeesFundedStatusOrACompletionNoticeUntilBought() {
        long nadaNoticesBefore = count("SELECT COUNT(*) FROM NOTIFICATIONS WHERE RECIPIENT_ID = ?", NADA);

        assertTrue(call(MARIAM, MessageType.CONTRIBUTION_CREATE,
                new ContributeRequest(SMART_WATCH, new BigDecimal("4000.00"))).isSuccess());

        assertEquals("FUNDED", status(SMART_WATCH));
        List<MyWishItem> mine = (List<MyWishItem>) call(NADA, MessageType.WISHLIST_LIST_MINE, null).getPayload();
        MyWishItem watch = mine.stream().filter(i -> i.getWishItemId() == SMART_WATCH).findFirst().orElseThrow();
        assertEquals("OPEN", watch.getStatus());
        assertEquals(nadaNoticesBefore, count("SELECT COUNT(*) FROM NOTIFICATIONS WHERE RECIPIENT_ID = ?", NADA));
        assertEquals(1, count("SELECT COUNT(*) FROM NOTIFICATIONS WHERE RECIPIENT_ID = ? AND TYPE = 'GIFT_COMPLETED'"
                + " AND MESSAGE LIKE '%Smart Watch%'", MARIAM));

        List<MyWishItem> mariamList = (List<MyWishItem>) call(MARIAM, MessageType.WISHLIST_LIST_MINE, null).getPayload();
        MyWishItem bought = mariamList.stream().filter(i -> i.getWishItemId() == COFFEE_MAKER).findFirst().orElseThrow();
        assertEquals("BOUGHT", bought.getStatus());
    }

    @Test
    void contribution_tellsContributorAndOtherBackersButNeverTheOwner() {
        long ownerBefore = addedNotices(ABDELRAHMAN);

        assertTrue(call(MARIAM, MessageType.CONTRIBUTION_CREATE,
                new ContributeRequest(HEADPHONES, new BigDecimal("100.00"))).isSuccess());

        assertEquals(1, count("SELECT COUNT(*) FROM NOTIFICATIONS WHERE RECIPIENT_ID = ? AND TYPE = 'CONTRIBUTION_ADDED'"
                + " AND MESSAGE LIKE 'You chipped in EGP 100.00%1100.00 left'", MARIAM));
        assertEquals(1, count("SELECT COUNT(*) FROM NOTIFICATIONS WHERE RECIPIENT_ID = ? AND TYPE = 'CONTRIBUTION_ADDED'"
                + " AND MESSAGE NOT LIKE 'You %' AND MESSAGE LIKE '%Wireless Headphones%'", NADA));
        assertEquals(ownerBefore, addedNotices(ABDELRAHMAN));
    }

    @Test
    void contributionThatFundsTheGift_sendsGiftCompletedInstead() {
        assertTrue(call(MARIAM, MessageType.CONTRIBUTION_CREATE,
                new ContributeRequest(HEADPHONES, new BigDecimal("1200.00"))).isSuccess());

        assertEquals(0, addedNotices(MARIAM));
        assertEquals(1, count("SELECT COUNT(*) FROM NOTIFICATIONS WHERE RECIPIENT_ID = ? AND TYPE = 'GIFT_COMPLETED'", NADA));
    }

    @Test
    void databaseFromBeforeContributionNotices_isMigratedOnStartup() {
        execute("ALTER TABLE NOTIFICATIONS DROP CONSTRAINT CK_NOTIF_REF");
        execute("ALTER TABLE NOTIFICATIONS DROP CONSTRAINT CK_NOTIF_TYPE");
        execute("ALTER TABLE NOTIFICATIONS ADD CONSTRAINT CK_NOTIF_TYPE CHECK (TYPE IN ('FRIEND_REQUEST', "
                + "'FRIEND_ACCEPTED', 'GIFT_COMPLETED', 'GIFT_RECEIVED', 'CONTRIBUTION_REFUNDED'))");
        execute("ALTER TABLE NOTIFICATIONS ADD CONSTRAINT CK_NOTIF_REF CHECK ("
                + "(TYPE IN ('FRIEND_REQUEST', 'FRIEND_ACCEPTED') AND FRIENDSHIP_ID IS NOT NULL AND COMPLETION_ID IS NULL) "
                + "OR (TYPE IN ('GIFT_COMPLETED', 'GIFT_RECEIVED') AND FRIENDSHIP_ID IS NULL) "
                + "OR (TYPE = 'CONTRIBUTION_REFUNDED' AND FRIENDSHIP_ID IS NULL AND COMPLETION_ID IS NULL))");
        database.shutdown();
        database = new Database(tempDir.resolve("refund-test-db"));
        database.initialize();
        tx = new TransactionRunner(database);

        execute("INSERT INTO NOTIFICATIONS (RECIPIENT_ID, TYPE, MESSAGE) VALUES (?, 'CONTRIBUTION_ADDED', 'ok')", MARIAM);
        assertEquals(1, addedNotices(MARIAM));
    }

    private long addedNotices(int userId) {
        return count("SELECT COUNT(*) FROM NOTIFICATIONS WHERE RECIPIENT_ID = ? AND TYPE = 'CONTRIBUTION_ADDED'", userId);
    }

    private Response call(int userId, MessageType type, Serializable payload) {
        return dispatcher.dispatch(Request.of(type, payload), TestSessions.signedIn(userId, dispatcher, sessions));
    }

    private long refundNotices(int userId) {
        return count("SELECT COUNT(*) FROM NOTIFICATIONS WHERE RECIPIENT_ID = ? AND TYPE = 'CONTRIBUTION_REFUNDED'", userId);
    }

    private String status(int wishItemId) {
        return tx.withConnection(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT STATUS FROM wish_items WHERE wish_item_id = ?")) {
                statement.setInt(1, wishItemId);
                try (ResultSet row = statement.executeQuery()) {
                    return row.next() ? row.getString(1) : null;
                }
            }
        });
    }

    private String friendshipStatus(int first, int second) {
        return tx.withConnection(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT STATUS FROM FRIENDSHIPS WHERE USER_LOW_ID = ? AND USER_HIGH_ID = ?")) {
                statement.setInt(1, Math.min(first, second));
                statement.setInt(2, Math.max(first, second));
                try (ResultSet row = statement.executeQuery()) {
                    return row.next() ? row.getString(1) : null;
                }
            }
        });
    }

    private long count(String sql, Object... params) {
        return tx.withConnection(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                bind(statement, params);
                try (ResultSet row = statement.executeQuery()) {
                    return row.next() ? row.getLong(1) : 0L;
                }
            }
        });
    }

    private void execute(String sql, Object... params) {
        tx.withConnectionVoid(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                bind(statement, params);
                statement.executeUpdate();
            }
        });
    }

    private static void bind(PreparedStatement statement, Object[] params) throws java.sql.SQLException {
        for (int i = 0; i < params.length; i++) {
            Object value = params[i];
            if (value instanceof Long number) {
                statement.setLong(i + 1, number);
            } else {
                statement.setInt(i + 1, (Integer) value);
            }
        }
    }
}
