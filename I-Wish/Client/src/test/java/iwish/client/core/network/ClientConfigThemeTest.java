package iwish.client.core.network;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ClientConfigThemeTest {

    @Test
    void parseTheme_validAndInvalidValues_fallsBackToSystem() {
        assertEquals(ClientConfig.ThemePreference.LIGHT, ClientConfig.parseTheme("light"));
        assertEquals(ClientConfig.ThemePreference.LIGHT, ClientConfig.parseTheme("  LIGHT "));
        assertEquals(ClientConfig.ThemePreference.DARK, ClientConfig.parseTheme("dark"));
        assertEquals(ClientConfig.ThemePreference.DARK, ClientConfig.parseTheme(" Dark "));
        assertEquals(ClientConfig.ThemePreference.SYSTEM, ClientConfig.parseTheme("system"));
        assertEquals(ClientConfig.ThemePreference.SYSTEM, ClientConfig.parseTheme(null));
        assertEquals(ClientConfig.ThemePreference.SYSTEM, ClientConfig.parseTheme("invalid-theme"));
    }

    @Test
    void loadFrom_missingFileAndSystemTheme_usesSystemAndRespectsDetector(@TempDir Path tempDir) {
        Path props = tempDir.resolve("client.properties");
        ClientConfig config = ClientConfig.loadFrom(props, null, () -> true);
        assertEquals(ClientConfig.ThemePreference.SYSTEM, config.getThemePreference());
        assertTrue(config.isDarkTheme());

        config.setThemePreference(ClientConfig.ThemePreference.LIGHT);
        assertFalse(config.isDarkTheme());

        ClientConfig reloaded = ClientConfig.loadFrom(props, null, () -> true);
        assertEquals(ClientConfig.ThemePreference.LIGHT, reloaded.getThemePreference());
        assertFalse(reloaded.isDarkTheme());
    }
}
