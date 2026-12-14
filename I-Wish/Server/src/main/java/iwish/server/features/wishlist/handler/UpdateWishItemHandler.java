package iwish.server.features.wishlist.handler;

import iwish.common.protocol.Request;
import iwish.common.protocol.Response;
import iwish.common.wishlist.UpdateWishItemRequest;
import iwish.server.core.net.ClientHandler;
import iwish.server.core.net.RequestHandler;
import iwish.server.features.wishlist.application.UpdateWishItemUseCase;
import iwish.server.features.wishlist.domain.WishlistException;
import java.util.Objects;

public class UpdateWishItemHandler implements RequestHandler {
    private final UpdateWishItemUseCase useCase;

    public UpdateWishItemHandler(UpdateWishItemUseCase useCase) {
        this.useCase = Objects.requireNonNull(useCase, "useCase");
    }

    @Override
    public Response handle(Request request, ClientHandler session) {
        if (!(request.getPayload() instanceof UpdateWishItemRequest payload)) {
            return WishlistResponses.malformed(request);
        }
        try {
            useCase.execute(session.getUserId(), payload.getWishItemId(), payload.getPriority(), payload.getNote());
            return Response.ok(request.getType(), request.getRequestId());
        } catch (WishlistException e) {
            return WishlistResponses.error(request, e);
        }
    }
}
