package iwish.client.features.chat.application;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class ChatValidatorTest {

    private final ChatValidator validator = new ChatValidator();

    @Test
    void validateMessage_nullEmptyOrBlank_returnsEmptyError() {
        assertEquals(ChatValidator.MSG_EMPTY, validator.validateMessage(null));
        assertEquals(ChatValidator.MSG_EMPTY, validator.validateMessage(""));
        assertEquals(ChatValidator.MSG_EMPTY, validator.validateMessage("   "));
        assertEquals(ChatValidator.MSG_EMPTY, validator.validateMessage("\n\t "));
    }

    @Test
    void validateMessage_lengthBoundaries_acceptsOneTo1000() {
        assertNull(validator.validateMessage("a"));
        assertNull(validator.validateMessage("a".repeat(1000)));
        assertEquals(ChatValidator.MSG_TOO_LONG, validator.validateMessage("a".repeat(1001)));
    }

    @Test
    void validateMessage_spacesAroundText_areNotCounted() {
        assertNull(validator.validateMessage("   " + "a".repeat(1000) + "   "));
        assertNull(validator.validateMessage("  أهلا  "));
    }

    @Test
    void normalize_stripsSpacesAndHandlesNull() {
        assertEquals("hi there", validator.normalize("  hi there \n"));
        assertEquals("", validator.normalize(null));
    }

    @Test
    void remainingCharacters_countsDownFrom1000() {
        assertEquals(1000, validator.remainingCharacters(null));
        assertEquals(995, validator.remainingCharacters(" hello "));
        assertEquals(-1, validator.remainingCharacters("a".repeat(1001)));
    }
}
