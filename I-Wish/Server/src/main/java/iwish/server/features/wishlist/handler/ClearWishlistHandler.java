package iwish.server.features.wishlist.handler;

import iwish.common.protocol.Request;
import iwish.common.protocol.Response;
import iwish.server.core.net.ClientHandler;
import iwish.server.core.net.RequestHandler;
import iwish.server.features.wishlist.application.ClearWishlistUseCase;
import java.util.Objects;

public class ClearWishlistHandler implements RequestHandler {
    private final ClearWishlistUseCase useCase;

    public ClearWishlistHandler(ClearWishlistUseCase useCase) {
        this.useCase = Objects.requireNonNull(useCase, "useCase");
    }

    @Override
    public Response handle(Request request, ClientHandler session) {
        int removed = useCase.execute(session.getUserId());
        return Response.ok(request.getType(), request.getRequestId(), removed);
    }
}
