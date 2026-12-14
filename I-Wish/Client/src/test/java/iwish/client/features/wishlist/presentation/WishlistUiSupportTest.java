package iwish.client.features.wishlist.presentation;

import static org.junit.jupiter.api.Assertions.assertEquals;


import org.junit.jupiter.api.Test;

class WishlistUiSupportTest {

    @Test
    void reportsRemovedAndRemainingCounts() {
        assertEquals("Cleared 3 item(s). 2 item(s) remain.", WishlistUiSupport.clearedMessage(3, 2));
    }

    @Test
    void reportsZeroRemaining() {
        assertEquals("Cleared 1 item(s). 0 item(s) remain.", WishlistUiSupport.clearedMessage(1, 0));
    }

    @Test
    void reportsNothingToClear() {
        assertEquals("No unbought items to clear.", WishlistUiSupport.clearedMessage(0, 4));
    }
}
