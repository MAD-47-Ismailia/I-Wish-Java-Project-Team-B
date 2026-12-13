package iwish.client.features.wishlist.presentation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import iwish.common.wishlist.MyWishItem;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class MyWishlistStateTest {

    @Test
    void setItems_replacesObservableList() {
        MyWishlistState state = new MyWishlistState();
        List<MyWishItem> items = List.of(
                new MyWishItem(1, 10, "Headphones", new BigDecimal("3200.00"), 1, "Note", "OPEN"),
                new MyWishItem(2, 11, "Clean Code", new BigDecimal("700.00"), 2, null, "FUNDED"));

        state.setItems(items);

        assertEquals(2, state.getItems().size());
        assertEquals("Headphones", state.getItems().get(0).getProductName());

        state.setItems(null);
        assertTrue(state.getItems().isEmpty());
    }

    @Test
    void statusMessages_toggleErrorFlag() {
        MyWishlistState state = new MyWishlistState();

        state.setError("Item locked");
        assertTrue(state.statusIsErrorProperty().get());
        assertEquals("Item locked", state.statusTextProperty().get());

        state.setSuccess("Updated");
        assertFalse(state.statusIsErrorProperty().get());
        assertEquals("Updated", state.statusTextProperty().get());
    }
}
