package iwish.server.features.wishlist.application;

import iwish.server.core.db.TransactionRunner;
import iwish.server.features.wishlist.domain.CatalogRepository;
import iwish.server.features.wishlist.domain.CatalogRepository.ProductRow;
import java.util.List;
import java.util.Objects;

public final class ListCatalogUseCase {
    private final TransactionRunner transactionRunner;
    private final CatalogRepository catalogRepository;

    public ListCatalogUseCase(CatalogRepository catalogRepository) {
        this.transactionRunner = null;
        this.catalogRepository = Objects.requireNonNull(catalogRepository, "catalogRepository");
    }

    public ListCatalogUseCase(TransactionRunner transactionRunner, CatalogRepository catalogRepository) {
        this.transactionRunner = Objects.requireNonNull(transactionRunner, "transactionRunner");
        this.catalogRepository = Objects.requireNonNull(catalogRepository, "catalogRepository");
    }

    public List<ProductRow> execute() {
        return WishlistTransactions.run(transactionRunner, catalogRepository::findAllActive);
    }
}
