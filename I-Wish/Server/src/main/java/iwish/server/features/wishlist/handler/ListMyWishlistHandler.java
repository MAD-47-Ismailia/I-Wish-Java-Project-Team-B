package iwish.server.features.wishlist.handler;

import iwish.common.protocol.Request;
import iwish.common.protocol.Response;
import iwish.common.wishlist.MyWishItem;
import iwish.server.core.net.ClientHandler;
import iwish.server.core.net.RequestHandler;
import iwish.server.features.wishlist.application.ListMyWishlistUseCase;
import iwish.server.features.wishlist.domain.WishItemRepository.MyWishItemRow;
import java.util.ArrayList;
import java.util.Objects;

public class ListMyWishlistHandler implements RequestHandler {
    private final ListMyWishlistUseCase useCase;

    public ListMyWishlistHandler(ListMyWishlistUseCase useCase) {
        this.useCase = Objects.requireNonNull(useCase, "useCase");
    }

    @Override
    public Response handle(Request request, ClientHandler session) {
        int ownerId = session.getUserId();
        ArrayList<MyWishItem> items = new ArrayList<>();
        for (MyWishItemRow row : useCase.execute(ownerId)) {
            items.add(WishlistResponses.toDto(row));
        }
        return Response.ok(request.getType(), request.getRequestId(), items);
    }
}
