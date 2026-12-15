package iwish.client.features.wishlist.presentation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import iwish.common.wishlist.CatalogProduct;
import iwish.common.wishlist.MyWishItem;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class CatalogStateTest {

    @Test
    void setCatalog_tracksProductsAlreadyInWishlist() {
        CatalogState state = new CatalogState();
        List<CatalogProduct> catalog = List.of(
                new CatalogProduct(10, 1, "Electronics", "Headphones", "Wireless", new BigDecimal("3200.00"), null),
                new CatalogProduct(11, 2, "Books", "Clean Code", "Book", new BigDecimal("700.00"), null));
        List<MyWishItem> mine = List.of(
                new MyWishItem(5, 10, "Headphones", new BigDecimal("3200.00"), 1, "Black", "OPEN"));

        state.setCatalog(catalog, mine);

        assertEquals(2, state.getItems().size());
        assertTrue(state.isInWishlist(10));
        assertFalse(state.isInWishlist(11));

        state.markAdded(11);
        assertTrue(state.isInWishlist(11));
    }

    @Test
    void setSuccessAndError_updateFlagAndMessage() {
        CatalogState state = new CatalogState();

        state.setError("Failed");
        assertTrue(state.statusIsErrorProperty().get());
        assertEquals("Failed", state.statusTextProperty().get());

        state.setSuccess("Loaded");
        assertFalse(state.statusIsErrorProperty().get());
        assertEquals("Loaded", state.statusTextProperty().get());
    }

    @Test
    void filteringBySearchAndCategory_updatesVisibleItemsAndCategories() {
        CatalogState state = new CatalogState();
        List<CatalogProduct> catalog = List.of(
                new CatalogProduct(10, 1, "Electronics", "Headphones", "Wireless audio", new BigDecimal("3200.00"), null),
                new CatalogProduct(11, 2, "Books", "Clean Code", "Craftsmanship handbook", new BigDecimal("700.00"), null),
                new CatalogProduct(12, 1, "Electronics", "Mechanical Keyboard", "RGB switches", new BigDecimal("2100.00"), null));

        state.setCatalog(catalog, List.of());

        assertEquals(List.of("All", "Books", "Electronics"), List.copyOf(state.getCategories()));
        assertEquals(3, state.getVisibleItems().size());
        assertFalse(state.hasActiveFilter());

        state.setSelectedCategory("Electronics");
        assertEquals(2, state.getVisibleItems().size());
        assertTrue(state.hasActiveFilter());

        state.setSearchQuery("wireless");
        assertEquals(1, state.getVisibleItems().size());
        assertEquals(10, state.getVisibleItems().get(0).getProductId());

        state.clearFilters();
        assertEquals(3, state.getVisibleItems().size());
        assertFalse(state.hasActiveFilter());
    }
}
