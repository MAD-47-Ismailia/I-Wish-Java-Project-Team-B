package iwish.server.features.wishlist.application;

import iwish.server.features.wishlist.domain.CatalogRepository;
import iwish.server.features.wishlist.domain.CatalogRepository.CategoryRow;
import iwish.server.features.wishlist.domain.CatalogRepository.ProductRow;
import iwish.server.features.wishlist.domain.WishlistError;
import iwish.server.features.wishlist.domain.WishlistException;
import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public final class ManageCatalogUseCase {
    private static final Set<String> VALID_SOURCES = Set.of("ADMIN", "API", "CRAWLER");

    private final CatalogRepository catalogRepository;

    public ManageCatalogUseCase(CatalogRepository catalogRepository) {
        this.catalogRepository = Objects.requireNonNull(catalogRepository, "catalogRepository");
    }

    public List<ProductRow> listAll() {
        return catalogRepository.findAll();
    }

    public List<CategoryRow> listCategories() {
        return catalogRepository.findAllCategories();
    }

    public int addProduct(int categoryId, String name, String description, BigDecimal price, String imageUrl) {
        return addProduct(categoryId, name, description, price, imageUrl, "ADMIN", null, true);
    }

    public int addProduct(int categoryId, String name, String description, BigDecimal price,
                          String imageUrl, String source, String externalId, boolean active) {
        String cleanName = validateName(name);
        BigDecimal cleanPrice = validatePrice(price);
        String cleanSource = validateSource(source);
        int createdId = catalogRepository.insertProduct(
                categoryId, cleanName, trimOrNull(description), cleanPrice,
                trimOrNull(imageUrl), cleanSource, trimOrNull(externalId));
        if (!active) {
            catalogRepository.setActive(createdId, false);
        }
        return createdId;
    }

    public void updateProduct(int productId, int categoryId, String name, String description,
                              BigDecimal price, String imageUrl) {
        updateProduct(productId, categoryId, name, description, price, imageUrl, "ADMIN", null);
    }

    public void updateProduct(int productId, int categoryId, String name, String description,
                              BigDecimal price, String imageUrl, String source, String externalId) {
        String cleanName = validateName(name);
        BigDecimal cleanPrice = validatePrice(price);
        String cleanSource = validateSource(source);
        boolean updated = catalogRepository.updateProduct(
                productId, categoryId, cleanName, trimOrNull(description),
                cleanPrice, trimOrNull(imageUrl), cleanSource, trimOrNull(externalId));
        if (!updated) {
            throw new WishlistException(WishlistError.PRODUCT_NOT_FOUND);
        }
    }

    public void setActive(int productId, boolean active) {
        if (!catalogRepository.setActive(productId, active)) {
            throw new WishlistException(WishlistError.PRODUCT_NOT_FOUND);
        }
    }

    private static String validateName(String name) {
        if (name == null || name.isBlank()) {
            throw new WishlistException(WishlistError.INVALID_INPUT, "Product name is required.");
        }
        return name.trim();
    }

    private static BigDecimal validatePrice(BigDecimal price) {
        if (price == null || price.signum() <= 0) {
            throw new WishlistException(WishlistError.INVALID_INPUT, "Product price must be greater than zero.");
        }
        return price;
    }

    private static String validateSource(String source) {
        String normalized = (source == null || source.isBlank()) ? "ADMIN" : source.trim().toUpperCase();
        if (!VALID_SOURCES.contains(normalized)) {
            throw new WishlistException(WishlistError.INVALID_INPUT, "Invalid catalog source: " + source);
        }
        return normalized;
    }

    private static String trimOrNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
