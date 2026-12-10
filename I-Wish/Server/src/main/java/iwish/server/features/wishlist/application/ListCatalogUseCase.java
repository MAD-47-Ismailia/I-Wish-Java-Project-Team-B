package iwish.server.features.wishlist.application;

import iwish.server.features.wishlist.domain.CatalogRepository;
import iwish.server.features.wishlist.domain.CatalogRepository.ProductRow;
import java.util.List;
import java.util.Objects;

public final class ListCatalogUseCase {
    private final CatalogRepository catalogRepository;

    public ListCatalogUseCase(CatalogRepository catalogRepository) {
        this.catalogRepository = Objects.requireNonNull(catalogRepository, "catalogRepository");
    }

    public List<ProductRow> execute() {
        return catalogRepository.findAllActive();
    }
}
