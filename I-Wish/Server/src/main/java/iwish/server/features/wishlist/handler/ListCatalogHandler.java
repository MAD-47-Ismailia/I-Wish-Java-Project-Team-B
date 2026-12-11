package iwish.server.features.wishlist.handler;

import iwish.common.protocol.Request;
import iwish.common.protocol.Response;
import iwish.common.wishlist.CatalogProduct;
import iwish.server.core.net.ClientHandler;
import iwish.server.core.net.RequestHandler;
import iwish.server.features.wishlist.application.ListCatalogUseCase;
import iwish.server.features.wishlist.domain.CatalogRepository.ProductRow;
import java.util.ArrayList;
import java.util.Objects;

public class ListCatalogHandler implements RequestHandler {
    private final ListCatalogUseCase useCase;

    public ListCatalogHandler(ListCatalogUseCase useCase) {
        this.useCase = Objects.requireNonNull(useCase, "useCase");
    }

    @Override
    public Response handle(Request request, ClientHandler session) {
        ArrayList<CatalogProduct> items = new ArrayList<>();
        for (ProductRow row : useCase.execute()) {
            items.add(WishlistResponses.toDto(row));
        }
        return Response.ok(request.getType(), request.getRequestId(), items);
    }
}
