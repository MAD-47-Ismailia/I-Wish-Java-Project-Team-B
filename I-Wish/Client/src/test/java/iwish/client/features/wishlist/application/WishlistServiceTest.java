package iwish.client.features.wishlist.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import iwish.client.core.network.ServerTransport;
import iwish.client.core.network.ServiceException;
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
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class WishlistServiceTest {

    @Test
    void listCatalog_returnsCatalogProducts() {
        ArrayList<CatalogProduct> catalog = new ArrayList<>();
        catalog.add(new CatalogProduct(1, 2, "Electronics", "Headphones", "Wireless", new BigDecimal("3200.00"), null));
        FakeTransport transport = FakeTransport.answering(catalog);
        WishlistService service = new WishlistService(transport);

        List<CatalogProduct> result = service.listCatalog();

        assertEquals(MessageType.WISHLIST_LIST_CATALOG, transport.lastRequest.getType());
        assertNull(transport.lastRequest.getPayload());
        assertEquals(1, result.size());
        assertEquals("Headphones", result.get(0).getName());
    }

    @Test
    void addToWishlist_sendsProductPriorityAndNote_returnsWishItemId() {
        FakeTransport transport = FakeTransport.answering(Integer.valueOf(42));
        WishlistService service = new WishlistService(transport);

        int id = service.addToWishlist(10, "Birthday gift");

        assertEquals(MessageType.WISHLIST_ADD_ITEM, transport.lastRequest.getType());
        AddWishItemRequest payload = (AddWishItemRequest) transport.lastRequest.getPayload();
        assertEquals(10, payload.getProductId());
        assertEquals(WishlistService.DEFAULT_PRIORITY, payload.getPriority());
        assertEquals("Birthday gift", payload.getNote());
        assertEquals(42, id);
    }

    @Test
    void addToWishlist_duplicate_throwsFriendlyMessage() {
        FakeTransport transport = FakeTransport.failing(ErrorCode.ALREADY_EXISTS);
        WishlistService service = new WishlistService(transport);

        ServiceException ex = assertThrows(ServiceException.class, () -> service.addToWishlist(10, 2, "Please"));
        assertEquals(ErrorCode.ALREADY_EXISTS, ex.getErrorCode());
        assertEquals(WishlistService.MSG_ALREADY_EXISTS, ex.getMessage());
    }

    @Test
    void listMyWishlist_returnsMyWishItems() {
        ArrayList<MyWishItem> mine = new ArrayList<>();
        mine.add(new MyWishItem(7, 10, "Headphones", new BigDecimal("3200.00"), 1, "Black", "OPEN"));
        FakeTransport transport = FakeTransport.answering(mine);
        WishlistService service = new WishlistService(transport);

        List<MyWishItem> result = service.listMyWishlist();

        assertEquals(MessageType.WISHLIST_LIST_MINE, transport.lastRequest.getType());
        assertEquals(1, result.size());
        assertEquals(7, result.get(0).getWishItemId());
    }

    @Test
    void updateNote_sendsWishItemIdAndNote() {
        FakeTransport transport = FakeTransport.answering(null);
        WishlistService service = new WishlistService(transport);

        service.updateNote(7, "Silver edition");

        assertEquals(MessageType.WISHLIST_UPDATE_ITEM, transport.lastRequest.getType());
        UpdateWishItemRequest payload = (UpdateWishItemRequest) transport.lastRequest.getPayload();
        assertEquals(7, payload.getWishItemId());
        assertEquals("Silver edition", payload.getNote());
    }

    @Test
    void updateWishItem_sendsWishItemIdPriorityAndNote() {
        FakeTransport transport = FakeTransport.answering(null);
        WishlistService service = new WishlistService(transport);

        service.updateWishItem(7, 4, "Silver edition");

        assertEquals(MessageType.WISHLIST_UPDATE_ITEM, transport.lastRequest.getType());
        UpdateWishItemRequest payload = (UpdateWishItemRequest) transport.lastRequest.getPayload();
        assertEquals(7, payload.getWishItemId());
        assertEquals(Integer.valueOf(4), payload.getPriority());
        assertEquals("Silver edition", payload.getNote());
    }

    @Test
    void deleteWishItem_locked_throwsItemLockedMessage() {
        FakeTransport transport = FakeTransport.failing(ErrorCode.ITEM_LOCKED);
        WishlistService service = new WishlistService(transport);

        ServiceException ex = assertThrows(ServiceException.class, () -> service.deleteWishItem(7));
        assertEquals(MessageType.WISHLIST_DELETE_ITEM, transport.lastRequest.getType());
        assertEquals(7, ((DeleteWishItemRequest) transport.lastRequest.getPayload()).getWishItemId());
        assertEquals(ErrorCode.ITEM_LOCKED, ex.getErrorCode());
        assertEquals(WishlistService.MSG_ITEM_LOCKED, ex.getMessage());
    }

    @Test
    void clearWishlist_returnsRemovedCount() {
        FakeTransport transport = FakeTransport.answering(Integer.valueOf(3));
        WishlistService service = new WishlistService(transport);

        int removed = service.clearWishlist();

        assertEquals(MessageType.WISHLIST_CLEAR, transport.lastRequest.getType());
        assertEquals(3, removed);
    }

    @Test
    void listFriendWishlist_returnsFriendItems() {
        ArrayList<FriendWishItem> friendItems = new ArrayList<>();
        friendItems.add(new FriendWishItem(9, 5, 10, "Headphones",
                new BigDecimal("3200.00"), new BigDecimal("800.00"), 1, "Black", "OPEN"));
        FakeTransport transport = FakeTransport.answering(friendItems);
        WishlistService service = new WishlistService(transport);

        List<FriendWishItem> result = service.listFriendWishlist(5);

        assertEquals(MessageType.WISHLIST_LIST_FRIEND, transport.lastRequest.getType());
        assertEquals(5, ((ListFriendWishlistRequest) transport.lastRequest.getPayload()).getFriendId());
        assertEquals(1, result.size());
        assertEquals(new BigDecimal("800.00"), result.get(0).getCollected());
    }

    @Test
    void listFriendWishlist_notFriends_throwsNotFriendsMessage() {
        FakeTransport transport = FakeTransport.failing(ErrorCode.NOT_FRIENDS);
        WishlistService service = new WishlistService(transport);

        ServiceException ex = assertThrows(ServiceException.class, () -> service.listFriendWishlist(5));
        assertEquals(ErrorCode.NOT_FRIENDS, ex.getErrorCode());
        assertEquals(WishlistService.MSG_NOT_FRIENDS, ex.getMessage());
    }

    @Test
    void listCatalog_invalidPayload_throwsServerError() {
        FakeTransport transport = FakeTransport.answering("unexpected");
        WishlistService service = new WishlistService(transport);

        ServiceException ex = assertThrows(ServiceException.class, service::listCatalog);
        assertEquals(ErrorCode.SERVER_ERROR, ex.getErrorCode());
    }

    private static final class FakeTransport implements ServerTransport {
        private final Serializable payload;
        private final ErrorCode error;
        private Request lastRequest;

        private FakeTransport(Serializable payload, ErrorCode error) {
            this.payload = payload;
            this.error = error;
        }

        static FakeTransport answering(Serializable payload) {
            return new FakeTransport(payload, null);
        }

        static FakeTransport failing(ErrorCode error) {
            return new FakeTransport(null, error);
        }

        @Override
        public Response send(Request request) {
            lastRequest = request;
            if (error != null) {
                return Response.error(request.getType(), request.getRequestId(), error, "error");
            }
            return Response.ok(request.getType(), request.getRequestId(), payload);
        }

        @Override
        public void connect() {
        }

        @Override
        public void close() {
        }

        @Override
        public boolean isConnected() {
            return true;
        }
    }
}
