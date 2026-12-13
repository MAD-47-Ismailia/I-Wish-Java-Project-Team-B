package iwish.client.features.wishlist.presentation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import iwish.common.wishlist.FriendWishItem;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class FriendWishlistStateTest {

    @Test
    void progressAndRemaining_computedSafely() {
        FriendWishItem half = new FriendWishItem(1, 2, 3, "Headphones",
                new BigDecimal("1000.00"), new BigDecimal("250.00"), 1, "Black", "OPEN");
        FriendWishItem over = new FriendWishItem(2, 2, 4, "Book",
                new BigDecimal("500.00"), new BigDecimal("600.00"), 2, null, "FUNDED");

        assertEquals(0.25, FriendWishlistState.progressFor(half), 0.0001);
        assertEquals(new BigDecimal("750.00"), FriendWishlistState.remainingFor(half));
        assertEquals(1.0, FriendWishlistState.progressFor(over), 0.0001);
        assertEquals(BigDecimal.ZERO, FriendWishlistState.remainingFor(over));
        assertEquals(0.0, FriendWishlistState.progressFor(null));
    }

    @Test
    void setItems_updatesObservableList() {
        FriendWishlistState state = new FriendWishlistState();
        FriendWishItem item = new FriendWishItem(1, 2, 3, "Headphones",
                new BigDecimal("1000.00"), BigDecimal.ZERO, 1, null, "OPEN");

        state.setItems(List.of(item));
        assertEquals(1, state.getItems().size());

        state.setItems(null);
        assertTrue(state.getItems().isEmpty());
    }
}
