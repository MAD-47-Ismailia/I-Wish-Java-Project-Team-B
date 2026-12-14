package iwish.client.features.wishlist.application;

import iwish.client.core.network.ServerTransport;
import iwish.client.core.network.ServiceException;
import iwish.client.core.network.UserMessages;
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
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class WishlistService {

    public static final int DEFAULT_PRIORITY = 1;

    public static final String MSG_NOT_SIGNED_IN = "Please sign in first.";
    public static final String MSG_NOT_FOUND = "This item is no longer available.";
    public static final String MSG_ALREADY_EXISTS = "This item is already in your wish list.";
    public static final String MSG_ITEM_LOCKED = "This item already has contributions and cannot be removed.";
    public static final String MSG_NOT_FRIENDS = "You can only view wish lists of your friends.";
    public static final String MSG_INVALID_INPUT = "Please check the item details and try again.";
    public static final String MSG_SERVER_ERROR = UserMessages.GENERIC;

    private final ServerTransport connection;

    public WishlistService(ServerTransport connection) {
        this.connection = Objects.requireNonNull(connection, "connection");
    }

    public List<CatalogProduct> listCatalog() {
        Response response = connection.send(Request.of(MessageType.WISHLIST_LIST_CATALOG));
        return readList(response, CatalogProduct.class);
    }

    public int addToWishlist(int productId, String note) {
        return addToWishlist(productId, DEFAULT_PRIORITY, note);
    }

    public int addToWishlist(int productId, int priority, String note) {
        Response response = connection.send(Request.of(
                MessageType.WISHLIST_ADD_ITEM, new AddWishItemRequest(productId, priority, note)));
        return readInt(response);
    }

    public List<MyWishItem> listMyWishlist() {
        Response response = connection.send(Request.of(MessageType.WISHLIST_LIST_MINE));
        return readList(response, MyWishItem.class);
    }

    public void updateNote(int wishItemId, String note) {
        Response response = connection.send(Request.of(
                MessageType.WISHLIST_UPDATE_ITEM, new UpdateWishItemRequest(wishItemId, note)));
        checkSuccess(response);
    }

    public void updateWishItem(int wishItemId, int priority, String note) {
        Response response = connection.send(Request.of(
                MessageType.WISHLIST_UPDATE_ITEM, new UpdateWishItemRequest(wishItemId, priority, note)));
        checkSuccess(response);
    }

    public void deleteWishItem(int wishItemId) {
        Response response = connection.send(Request.of(
                MessageType.WISHLIST_DELETE_ITEM, new DeleteWishItemRequest(wishItemId)));
        checkSuccess(response);
    }

    public int clearWishlist() {
        Response response = connection.send(Request.of(MessageType.WISHLIST_CLEAR));
        return readInt(response);
    }

    public List<FriendWishItem> listFriendWishlist(int friendId) {
        Response response = connection.send(Request.of(
                MessageType.WISHLIST_LIST_FRIEND, new ListFriendWishlistRequest(friendId)));
        return readList(response, FriendWishItem.class);
    }

    private static <T> List<T> readList(Response response, Class<T> elementType) {
        checkSuccess(response);
        if (!(response.getPayload() instanceof List<?> items)) {
            throw new ServiceException(ErrorCode.SERVER_ERROR, MSG_SERVER_ERROR);
        }
        List<T> result = new ArrayList<>(items.size());
        for (Object item : items) {
            if (elementType.isInstance(item)) {
                result.add(elementType.cast(item));
            }
        }
        return result;
    }

    private static int readInt(Response response) {
        checkSuccess(response);
        if (response.getPayload() instanceof Integer value) {
            return value;
        }
        throw new ServiceException(ErrorCode.SERVER_ERROR, MSG_SERVER_ERROR);
    }

    private static void checkSuccess(Response response) {
        if (response.isSuccess()) {
            return;
        }
        ErrorCode code = response.getError();
        if (code == null) {
            throw new ServiceException(ErrorCode.SERVER_ERROR, MSG_SERVER_ERROR);
        }
        switch (code) {
            case NOT_AUTHENTICATED:
                throw new ServiceException(code, MSG_NOT_SIGNED_IN);
            case NOT_FOUND:
                throw new ServiceException(code, MSG_NOT_FOUND);
            case ALREADY_EXISTS:
                throw new ServiceException(code, MSG_ALREADY_EXISTS);
            case ITEM_LOCKED:
                throw new ServiceException(code, MSG_ITEM_LOCKED);
            case NOT_FRIENDS:
                throw new ServiceException(code, MSG_NOT_FRIENDS);
            case VALIDATION_FAILED:
                throw new ServiceException(code, MSG_INVALID_INPUT);
            default:
                throw new ServiceException(code, MSG_SERVER_ERROR);
        }
    }
}
