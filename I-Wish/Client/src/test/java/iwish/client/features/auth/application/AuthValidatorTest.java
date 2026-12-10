package iwish.client.features.auth.application;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.image.BufferedImage;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class AuthValidatorTest {

    private final AuthValidator validator = new AuthValidator();

    @Test
    void validateFullName_latinAndArabicBoundaries_acceptsValidAndRejectsInvalid() {
        assertNull(validator.validateFullName("  Ma  "));
        assertNull(validator.validateFullName("Maya Lin-O'Connor Jr."));
        assertNull(validator.validateFullName("مريم فاروق"));
        assertNull(validator.validateFullName("A".repeat(100)));

        assertNotNull(validator.validateFullName(null));
        assertNotNull(validator.validateFullName(" A "));
        assertNotNull(validator.validateFullName("A".repeat(101)));
        assertNotNull(validator.validateFullName("12345"));
        assertNotNull(validator.validateFullName("..."));
        assertNotNull(validator.validateFullName("Maya123"));
    }

    @Test
    void validateEmail_validAndInvalidFormats_returnsExpected() {
        assertNull(validator.validateEmail("  Maya.Lin@IWish.COM "));
        assertEquals("maya.lin@iwish.com", validator.normalizeEmail("  Maya.Lin@IWish.COM "));

        assertNotNull(validator.validateEmail(null));
        assertNotNull(validator.validateEmail(""));
        assertNotNull(validator.validateEmail("not-an-email"));
        assertNotNull(validator.validateEmail("a b@iwish.com"));
        assertNotNull(validator.validateEmail("a".repeat(246) + "@iwish.com"));
    }

    @Test
    void validateRegistrationPassword_lengthAndCompositionBoundaries_returnsExpected() {
        assertNull(validator.validateRegistrationPassword("abcd1234"));
        assertNull(validator.validateRegistrationPassword("a1" + "x".repeat(126)));

        assertNotNull(validator.validateRegistrationPassword(null));
        assertNotNull(validator.validateRegistrationPassword("abc1234"));
        assertNotNull(validator.validateRegistrationPassword("a1" + "x".repeat(127)));
        assertNotNull(validator.validateRegistrationPassword("abcdefgh"));
        assertNotNull(validator.validateRegistrationPassword("12345678"));
    }

    @Test
    void validateConfirmPassword_matchingAndMismatch_returnsExpected() {
        assertNull(validator.validateConfirmPassword("Secret123", "Secret123"));
        assertNotNull(validator.validateConfirmPassword("Secret123", "Secret124"));
        assertNotNull(validator.validateConfirmPassword("Secret123", null));
    }

    @Test
    void validateBirthDate_ageThirteenAndFutureBoundaries_returnsExpected() {
        LocalDate today = LocalDate.of(2026, 12, 10);

        assertNull(validator.validateBirthDate(today.minusYears(13), today));
        assertNull(validator.validateBirthDate(today.minusYears(120), today));

        assertNotNull(validator.validateBirthDate(null, today));
        assertNotNull(validator.validateBirthDate(today.plusDays(1), today));
        assertNotNull(validator.validateBirthDate(today.minusYears(13).plusDays(1), today));
        assertNotNull(validator.validateBirthDate(today.minusYears(120).minusDays(1), today));
    }

    @Test
    void validateLoginPassword_legacyShortPassword_acceptedWhenNonEmpty() {
        assertNull(validator.validateLoginPassword("1234"));
        assertNotNull(validator.validateLoginPassword(""));
        assertNotNull(validator.validateLoginPassword(null));
    }

    @Test
    void validateAvatar_optionalValidAndInvalidFiles_returnsExpected(@TempDir Path tempDir) throws Exception {
        assertNull(validator.validateAvatar((Path) null));

        Path validPng = tempDir.resolve("avatar.png");
        BufferedImage img = new BufferedImage(80, 80, BufferedImage.TYPE_INT_RGB);
        ImageIO.write(img, "png", validPng.toFile());
        assertNull(validator.validateAvatar(validPng));

        Path tooSmall = tempDir.resolve("small.png");
        ImageIO.write(new BufferedImage(63, 64, BufferedImage.TYPE_INT_RGB), "png", tooSmall.toFile());
        assertNotNull(validator.validateAvatar(tooSmall));

        Path fakePng = tempDir.resolve("fake.png");
        Files.writeString(fakePng, "not an image", StandardCharsets.UTF_8);
        assertNotNull(validator.validateAvatar(fakePng));

        Path badExt = tempDir.resolve("avatar.gif");
        ImageIO.write(img, "gif", badExt.toFile());
        assertNotNull(validator.validateAvatar(badExt));
    }
}
