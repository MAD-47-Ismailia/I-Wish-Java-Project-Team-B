package iwish.server.features.wishlist;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import iwish.common.protocol.ErrorCode;
import iwish.common.protocol.MessageType;
import iwish.common.protocol.Request;
import iwish.common.protocol.Response;
import iwish.common.wishlist.AddWishItemRequest;
import iwish.common.wishlist.CatalogProduct;
import iwish.common.wishlist.DeleteWishItemRequest;
import iwish.common.wishlist.FriendWishItem;
import iwish.common.wishlist.ListFriendWishlistRequest;
import iwish.common.wishlist.MyWishItem;
import iwish.common.wishlist.UpdateWishItemRequest;
import iwish.server.ServerConfig;
import iwish.server.core.AppContext;
import iwish.server.core.db.Database;
import iwish.server.core.db.TransactionConnection;
import iwish.server.core.db.TransactionRunner;
import iwish.server.core.net.RequestDispatcher;
import iwish.server.core.net.SessionRegistry;
import iwish.server.features.contribution.ContributionModule;
import iwish.server.features.contribution.api.RefundApi;
import iwish.server.features.friends.application.FriendsApiImpl;
import iwish.server.features.friends.data.JdbcFriendshipRepository;
import iwish.server.features.notification.NotificationModule;
import java.io.Serializable;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class WishlistFeatureTest {

    @TempDir
    Path tempDir;

    private Database database;
    private RequestDispatcher dispatcher;
    private SessionRegistry sessions;

    @BeforeEach
    void setUp() {
        database = new Database(tempDir.resolve("wishlist-test-db"));
        database.initialize();
        TransactionRunner tx = new TransactionRunner(database);
        TransactionConnection connections = new TransactionConnection(tx);
        sessions = new SessionRegistry();
        dispatcher = new RequestDispatcher();
        RefundApi refunds = ContributionModule.refundApi(tx, new NotificationModule(tx).getApi());
        new WishlistModule(tx, new FriendsApiImpl(new JdbcFriendshipRepository(connections)), refunds)
                .register(dispatcher);
    }

    @AfterEach
    void tearDown() {
        database.shutdown();
    }

    @Test
    @SuppressWarnings("unchecked")
    void listCatalogAndMyWishlist_returnSeededItems() {
        Response catalogResponse = call(4, MessageType.WISHLIST_LIST_CATALOG, null);
        assertTrue(catalogResponse.isSuccess(), String.valueOf(catalogResponse));
        List<CatalogProduct> catalog = (List<CatalogProduct>) catalogResponse.getPayload();
        assertEquals(17, catalog.size());

        Response mineResponse = call(4, MessageType.WISHLIST_LIST_MINE, null);
        assertTrue(mineResponse.isSuccess(), String.valueOf(mineResponse));
        List<MyWishItem> mine = (List<MyWishItem>) mineResponse.getPayload();
        assertEquals(2, mine.size());
    }

    @Test
    @SuppressWarnings("unchecked")
    void addUpdateDelete_lifecycleAndErrorMapping() {
        List<CatalogProduct> catalog = (List<CatalogProduct>) call(4, MessageType.WISHLIST_LIST_CATALOG, null)
                .getPayload();
        int backpackId = catalog.stream()
                .filter(p -> "Backpack".equals(p.getName()))
                .findFirst()
                .orElseThrow()
                .getProductId();

        Response added = call(4, MessageType.WISHLIST_ADD_ITEM, new AddWishItemRequest(backpackId, 2, "  Travel bag  "));
        assertTrue(added.isSuccess(), String.valueOf(added));
        int wishItemId = (Integer) added.getPayload();

        assertEquals(ErrorCode.ALREADY_EXISTS,
                call(4, MessageType.WISHLIST_ADD_ITEM, new AddWishItemRequest(backpackId, 1, null)).getError());
        assertEquals(ErrorCode.VALIDATION_FAILED,
                call(4, MessageType.WISHLIST_ADD_ITEM, new AddWishItemRequest(backpackId, 9, null)).getError());
        assertEquals(ErrorCode.NOT_FOUND,
                call(4, MessageType.WISHLIST_ADD_ITEM, new AddWishItemRequest(9999, 1, null)).getError());

        Response updated = call(4, MessageType.WISHLIST_UPDATE_ITEM, new UpdateWishItemRequest(wishItemId, 4, "Carry-on"));
        assertTrue(updated.isSuccess(), String.valueOf(updated));
        assertEquals(ErrorCode.VALIDATION_FAILED,
                call(4, MessageType.WISHLIST_UPDATE_ITEM, new UpdateWishItemRequest(wishItemId, 6, "Carry-on")).getError());
        assertEquals(ErrorCode.NOT_FOUND,
                call(2, MessageType.WISHLIST_UPDATE_ITEM, new UpdateWishItemRequest(wishItemId, "Hack")).getError());

        List<MyWishItem> mine = (List<MyWishItem>) call(4, MessageType.WISHLIST_LIST_MINE, null).getPayload();
        MyWishItem updatedItem = mine.stream()
                .filter(i -> i.getWishItemId() == wishItemId)
                .findFirst()
                .orElseThrow();
        assertEquals(4, updatedItem.getPriority());
        assertEquals("Carry-on", updatedItem.getNote());
        assertEquals("OPEN", updatedItem.getStatus());

        assertEquals(ErrorCode.ITEM_LOCKED,
                call(5, MessageType.WISHLIST_DELETE_ITEM, new DeleteWishItemRequest(7)).getError());

        Response deleted = call(4, MessageType.WISHLIST_DELETE_ITEM, new DeleteWishItemRequest(wishItemId));
        assertTrue(deleted.isSuccess(), String.valueOf(deleted));
        List<MyWishItem> afterDelete = (List<MyWishItem>) call(4, MessageType.WISHLIST_LIST_MINE, null).getPayload();
        assertFalse(afterDelete.stream().anyMatch(i -> i.getWishItemId() == wishItemId));
    }

    @Test
    @SuppressWarnings("unchecked")
    void clearWishlist_deletesEverythingExceptBoughtItems() {
        Response cleared = call(5, MessageType.WISHLIST_CLEAR, null);
        assertTrue(cleared.isSuccess(), String.valueOf(cleared));
        assertEquals(1, (Integer) cleared.getPayload());

        List<MyWishItem> remaining = (List<MyWishItem>) call(5, MessageType.WISHLIST_LIST_MINE, null).getPayload();
        assertEquals(1, remaining.size());
        assertEquals(7, remaining.get(0).getWishItemId());
        assertEquals("BOUGHT", remaining.get(0).getStatus());
    }

    @Test
    @SuppressWarnings("unchecked")
    void listFriendWishlist_checksFriendshipAndReturnsCollectedAmount() {
        Response friendList = call(4, MessageType.WISHLIST_LIST_FRIEND, new ListFriendWishlistRequest(2));
        assertTrue(friendList.isSuccess(), String.valueOf(friendList));
        List<FriendWishItem> items = (List<FriendWishItem>) friendList.getPayload();
        assertEquals(2, items.size());
        FriendWishItem headphones = items.stream()
                .filter(i -> "Wireless Headphones".equals(i.getProductName()))
                .findFirst()
                .orElseThrow();
        assertEquals(0, new BigDecimal("2000.00").compareTo(headphones.getCollected()));

        assertEquals(ErrorCode.NOT_FRIENDS,
                call(4, MessageType.WISHLIST_LIST_FRIEND, new ListFriendWishlistRequest(5)).getError());
        assertEquals(ErrorCode.NOT_FRIENDS,
                call(4, MessageType.WISHLIST_LIST_FRIEND, new ListFriendWishlistRequest(4)).getError());
    }

    @Test
    void malformedPayloads_returnValidationFailed() {
        assertEquals(ErrorCode.VALIDATION_FAILED,
                call(4, MessageType.WISHLIST_ADD_ITEM, "bad").getError());
        assertEquals(ErrorCode.VALIDATION_FAILED,
                call(4, MessageType.WISHLIST_UPDATE_ITEM, "bad").getError());
        assertEquals(ErrorCode.VALIDATION_FAILED,
                call(4, MessageType.WISHLIST_DELETE_ITEM, "bad").getError());
        assertEquals(ErrorCode.VALIDATION_FAILED,
                call(4, MessageType.WISHLIST_LIST_FRIEND, "bad").getError());
    }

    @Test
    @SuppressWarnings("unchecked")
    void appContext_registersAllWishlistHandlers() {
        AppContext context = new AppContext(new ServerConfig(0, tempDir.resolve("appctx")));
        context.initialize();
        try {
            SessionRegistry appSessions = context.getSessionRegistry();
            RequestDispatcher appDispatcher = context.getRequestDispatcher();
            Response response = appDispatcher.dispatch(
                    Request.of(MessageType.WISHLIST_LIST_CATALOG, null),
                    TestSessions.signedIn(4, appDispatcher, appSessions));
            assertTrue(response.isSuccess(), String.valueOf(response));
            List<CatalogProduct> catalog = (List<CatalogProduct>) response.getPayload();
            assertEquals(17, catalog.size());
        } finally {
            context.shutdown();
        }
    }

    private Response call(int userId, MessageType type, Serializable payload) {
        return dispatcher.dispatch(Request.of(type, payload), TestSessions.signedIn(userId, dispatcher, sessions));
    }
}
