package iwish.server.features.wishlist.domain;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface CatalogRepository {
    List<ProductRow> findAllActive();

    List<ProductRow> findAll();

    Optional<ProductRow> findActiveById(int productId);

    List<CategoryRow> findAllCategories();

    int insertProduct(
            int categoryId,
            String name,
            String description,
            BigDecimal price,
            String imageUrl,
            String source,
            String externalId);

    default int insertProduct(int categoryId, String name, String description, BigDecimal price, String imageUrl) {
        return insertProduct(categoryId, name, description, price, imageUrl, "ADMIN", null);
    }

    boolean updateProduct(
            int productId,
            int categoryId,
            String name,
            String description,
            BigDecimal price,
            String imageUrl,
            String source,
            String externalId);

    default boolean updateProduct(
            int productId, int categoryId, String name, String description, BigDecimal price, String imageUrl) {
        return updateProduct(productId, categoryId, name, description, price, imageUrl, "ADMIN", null);
    }

    boolean setActive(int productId, boolean active);

    record CategoryRow(int categoryId, String name, String description) {}

    record ProductRow(
            int productId,
            int categoryId,
            String categoryName,
            String name,
            String description,
            BigDecimal price,
            String imageUrl,
            String source,
            String externalId,
            boolean active) {}
}
