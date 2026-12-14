package iwish.server.features.wishlist.application;

import iwish.server.features.wishlist.domain.WishlistError;
import iwish.server.features.wishlist.domain.WishlistException;

final class WishlistInputValidator {
    private static final int MIN_PRIORITY = 1;
    private static final int MAX_PRIORITY = 5;
    private static final int MAX_NOTE_LENGTH = 255;

    private WishlistInputValidator() {
    }

    static void validatePriority(int priority) {
        if (priority < MIN_PRIORITY || priority > MAX_PRIORITY) {
            throw new WishlistException(WishlistError.INVALID_INPUT, "Priority must be between 1 and 5.");
        }
    }

    static String normalizeNote(String note) {
        if (note == null || note.isBlank()) {
            return null;
        }
        String trimmed = note.trim();
        if (trimmed.length() > MAX_NOTE_LENGTH) {
            throw new WishlistException(WishlistError.INVALID_INPUT, "Note cannot exceed 255 characters.");
        }
        return trimmed;
    }
}
