package iwish.server.features.wishlist.handler;

import iwish.common.protocol.Request;
import iwish.common.protocol.Response;
import iwish.common.wishlist.FriendWishItem;
import iwish.common.wishlist.ListFriendWishlistRequest;
import iwish.server.core.net.ClientHandler;
import iwish.server.core.net.RequestHandler;
import iwish.server.features.wishlist.application.ListFriendWishlistUseCase;
import iwish.server.features.wishlist.domain.WishItemRepository.FriendWishItemRow;
import iwish.server.features.wishlist.domain.WishlistException;
import java.util.ArrayList;
import java.util.Objects;

public class ListFriendWishlistHandler implements RequestHandler {
    private final ListFriendWishlistUseCase useCase;

    public ListFriendWishlistHandler(ListFriendWishlistUseCase useCase) {
        this.useCase = Objects.requireNonNull(useCase, "useCase");
    }

    @Override
    public Response handle(Request request, ClientHandler session) {
        if (!(request.getPayload() instanceof ListFriendWishlistRequest payload)) {
            return WishlistResponses.malformed(request);
        }
        try {
            ArrayList<FriendWishItem> items = new ArrayList<>();
            for (FriendWishItemRow row : useCase.execute(session.getUserId(), payload.getFriendId())) {
                items.add(WishlistResponses.toDto(row));
            }
            return Response.ok(request.getType(), request.getRequestId(), items);
        } catch (WishlistException e) {
            return WishlistResponses.error(request, e);
        }
    }
}
