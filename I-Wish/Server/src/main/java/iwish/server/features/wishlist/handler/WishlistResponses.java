package iwish.server.features.wishlist.handler;

import iwish.common.protocol.ErrorCode;
import iwish.common.protocol.Request;
import iwish.common.protocol.Response;
import iwish.common.wishlist.CatalogProduct;
import iwish.common.wishlist.FriendWishItem;
import iwish.common.wishlist.MyWishItem;
import iwish.server.features.wishlist.domain.CatalogRepository.ProductRow;
import iwish.server.features.wishlist.domain.WishItemRepository.FriendWishItemRow;
import iwish.server.features.wishlist.domain.WishItemRepository.MyWishItemRow;
import iwish.server.features.wishlist.domain.WishItemStatus;
import iwish.server.features.wishlist.domain.WishlistError;
import iwish.server.features.wishlist.domain.WishlistException;

final class WishlistResponses {
    private WishlistResponses() {
    }

    static Response malformed(Request request) {
        return Response.error(request.getType(), request.getRequestId(),
                ErrorCode.VALIDATION_FAILED, "Malformed request");
    }

    static Response error(Request request, WishlistException e) {
        return Response.error(request.getType(), request.getRequestId(),
                toErrorCode(e.error()), e.getMessage());
    }

    static ErrorCode toErrorCode(WishlistError error) {
        switch (error) {
            case PRODUCT_NOT_FOUND:
            case WISH_ITEM_NOT_FOUND:
                return ErrorCode.NOT_FOUND;
            case DUPLICATE_WISH_ITEM:
                return ErrorCode.ALREADY_EXISTS;
            case HAS_CONTRIBUTIONS:
            case ITEM_BOUGHT:
                return ErrorCode.ITEM_LOCKED;
            case NOT_FRIENDS:
                return ErrorCode.NOT_FRIENDS;
            case INVALID_INPUT:
                return ErrorCode.VALIDATION_FAILED;
            default:
                return ErrorCode.SERVER_ERROR;
        }
    }

    static CatalogProduct toDto(ProductRow row) {
        return new CatalogProduct(
                row.productId(),
                row.categoryId(),
                row.categoryName(),
                row.name(),
                row.description(),
                row.price(),
                row.imageUrl());
    }

    static MyWishItem toDto(MyWishItemRow row) {
        return new MyWishItem(
                row.wishItemId(),
                row.productId(),
                row.productName(),
                row.targetPrice(),
                row.priority(),
                row.note(),
                ownerVisibleStatus(row.status()));
    }

    private static String ownerVisibleStatus(WishItemStatus status) {
        return status == WishItemStatus.FUNDED ? WishItemStatus.OPEN.name() : status.name();
    }

    static FriendWishItem toDto(FriendWishItemRow row) {
        return new FriendWishItem(
                row.wishItemId(),
                row.ownerId(),
                row.productId(),
                row.productName(),
                row.targetPrice(),
                row.collected(),
                row.priority(),
                row.note(),
                row.status().name());
    }
}
