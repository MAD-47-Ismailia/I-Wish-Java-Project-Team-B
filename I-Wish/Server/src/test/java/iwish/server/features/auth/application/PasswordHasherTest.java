package iwish.server.features.auth.application;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Base64;
import org.junit.jupiter.api.Test;

class PasswordHasherTest {

    @Test
    void hash_validPassword_matchesPbkdf2FormatWithUniqueSalts() {
        PasswordHasher hasher = new PasswordHasher();

        String first = hasher.hash("Secret123!");
        String second = hasher.hash("Secret123!");

        assertNotEquals(first, second);
        String[] parts = first.split(":", -1);
        assertEquals(4, parts.length);
        assertEquals("pbkdf2-sha256", parts[0]);
        assertTrue(Integer.parseInt(parts[1]) >= 100_000);
        assertEquals(16, Base64.getDecoder().decode(parts[2]).length);
        assertEquals(32, Base64.getDecoder().decode(parts[3]).length);
    }

    @Test
    void verify_matchingAndWrongPasswords_returnsExpectedResult() {
        PasswordHasher hasher = new PasswordHasher();
        String stored = hasher.hash("Secret123!");

        assertTrue(hasher.verify("Secret123!", stored));
        assertFalse(hasher.verify("Wrong123!", stored));
        assertFalse(hasher.verify("Secret123!", "pbkdf2-sha256:bad:salt:hash"));
        assertFalse(hasher.verify(null, stored));
    }
}
