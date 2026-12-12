package iwish.server.features.wishlist.handler;

import iwish.common.protocol.Request;
import iwish.common.protocol.Response;
import iwish.common.wishlist.DeleteWishItemRequest;
import iwish.server.core.net.ClientHandler;
import iwish.server.core.net.RequestHandler;
import iwish.server.features.wishlist.application.DeleteWishItemUseCase;
import iwish.server.features.wishlist.domain.WishlistException;
import java.util.Objects;

public class DeleteWishItemHandler implements RequestHandler {
    private final DeleteWishItemUseCase useCase;

    public DeleteWishItemHandler(DeleteWishItemUseCase useCase) {
        this.useCase = Objects.requireNonNull(useCase, "useCase");
    }

    @Override
    public Response handle(Request request, ClientHandler session) {
        if (!(request.getPayload() instanceof DeleteWishItemRequest payload)) {
            return WishlistResponses.malformed(request);
        }
        try {
            useCase.execute(session.getUserId(), payload.getWishItemId());
            return Response.ok(request.getType(), request.getRequestId());
        } catch (WishlistException e) {
            return WishlistResponses.error(request, e);
        }
    }
}
