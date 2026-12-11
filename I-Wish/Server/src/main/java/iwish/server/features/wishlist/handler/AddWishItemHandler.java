package iwish.server.features.wishlist.handler;

import iwish.common.protocol.Request;
import iwish.common.protocol.Response;
import iwish.common.wishlist.AddWishItemRequest;
import iwish.server.core.net.ClientHandler;
import iwish.server.core.net.RequestHandler;
import iwish.server.features.wishlist.application.AddWishItemUseCase;
import iwish.server.features.wishlist.domain.WishlistException;
import java.util.Objects;

public class AddWishItemHandler implements RequestHandler {
    private final AddWishItemUseCase useCase;

    public AddWishItemHandler(AddWishItemUseCase useCase) {
        this.useCase = Objects.requireNonNull(useCase, "useCase");
    }

    @Override
    public Response handle(Request request, ClientHandler session) {
        if (!(request.getPayload() instanceof AddWishItemRequest payload)) {
            return WishlistResponses.malformed(request);
        }
        try {
            int wishItemId = useCase.execute(
                    session.getUserId(),
                    payload.getProductId(),
                    payload.getPriority(),
                    payload.getNote());
            return Response.ok(request.getType(), request.getRequestId(), wishItemId);
        } catch (WishlistException e) {
            return WishlistResponses.error(request, e);
        }
    }
}
