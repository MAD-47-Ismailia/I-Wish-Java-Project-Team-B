package iwish.client.core.network;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.CodeSource;
import java.util.Locale;
import java.util.Objects;
import java.util.Properties;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;

public final class ClientConfig {

    public enum ThemePreference {
        LIGHT("light"),
        DARK("dark"),
        SYSTEM("system");

        private final String propertyValue;

        ThemePreference(String propertyValue) {
            this.propertyValue = propertyValue;
        }

        public String getPropertyValue() {
            return propertyValue;
        }
    }

    public static final String DEFAULT_HOST = "localhost";
    public static final int DEFAULT_PORT = 5005;
    public static final int MAX_FRAME_BYTES = 1_048_576;
    public static final long REQUEST_TIMEOUT_MS = 5_000L;
    public static final int CONNECT_TIMEOUT_MS = 5_000;
    public static final String OBJECT_INPUT_FILTER =
            "maxdepth=10;maxbytes=1048576;maxarray=65536;iwish.common.**;java.lang.*;java.math.*;java.time.*;java.util.*;!*";

    private static final String PROPERTIES_FILE = "client.properties";

    private final Path propertiesPath;
    private final BooleanSupplier systemDarkDetector;
    private volatile String host;
    private volatile int port;
    private volatile boolean animationsEnabled;
    private volatile ThemePreference themePreference;

    private ClientConfig(Path propertiesPath,
                         String host,
                         int port,
                         boolean animationsEnabled,
                         ThemePreference themePreference,
                         BooleanSupplier systemDarkDetector) {
        this.propertiesPath = Objects.requireNonNull(propertiesPath, "propertiesPath");
        this.host = host;
        this.port = port;
        this.animationsEnabled = animationsEnabled;
        this.themePreference = Objects.requireNonNull(themePreference, "themePreference");
        this.systemDarkDetector = Objects.requireNonNull(systemDarkDetector, "systemDarkDetector");
    }

    public static ThemePreference parseTheme(String raw) {
        if (raw == null) {
            return ThemePreference.SYSTEM;
        }
        String normalized = raw.trim().toLowerCase(Locale.ROOT);
        return switch (normalized) {
            case "light" -> ThemePreference.LIGHT;
            case "dark" -> ThemePreference.DARK;
            default -> ThemePreference.SYSTEM;
        };
    }

    public static ClientConfig load(String[] args) {
        return loadFrom(resolveDefaultPropertiesPath(), args);
    }

    public static ClientConfig loadFrom(Path propertiesPath, String[] args) {
        return loadFrom(propertiesPath, args, ClientConfig::detectSystemDarkTheme);
    }

    static ClientConfig loadFrom(Path propertiesPath, String[] args, BooleanSupplier systemDarkDetector) {
        Properties props = new Properties();
        if (Files.isRegularFile(propertiesPath)) {
            try (InputStream in = Files.newInputStream(propertiesPath)) {
                props.load(in);
            } catch (IOException ignored) {
            }
        } else {
            props.setProperty("host", DEFAULT_HOST);
            props.setProperty("port", Integer.toString(DEFAULT_PORT));
            props.setProperty("animations", "on");
            props.setProperty("theme", ThemePreference.SYSTEM.getPropertyValue());
            writePropertiesQuietly(propertiesPath, props);
        }

        String host = cleanHost(props.getProperty("host", DEFAULT_HOST));
        int port = parsePort(props.getProperty("port", Integer.toString(DEFAULT_PORT)), DEFAULT_PORT);
        boolean animations = !"off".equalsIgnoreCase(props.getProperty("animations", "on").trim());
        ThemePreference themePreference = parseTheme(props.getProperty("theme", ThemePreference.SYSTEM.getPropertyValue()));

        if (args != null) {
            for (String arg : args) {
                if (arg == null) {
                    continue;
                }
                if (arg.startsWith("--server=")) {
                    String value = arg.substring("--server=".length()).trim();
                    int colon = value.lastIndexOf(':');
                    if (colon > 0 && colon < value.length() - 1) {
                        host = cleanHost(value.substring(0, colon));
                        port = parsePort(value.substring(colon + 1), port);
                    } else if (!value.isEmpty()) {
                        host = cleanHost(value);
                    }
                } else if (arg.startsWith("--animations=")) {
                    animations = !"off".equalsIgnoreCase(arg.substring("--animations=".length()).trim());
                } else if (arg.startsWith("--theme=")) {
                    themePreference = parseTheme(arg.substring("--theme=".length()));
                }
            }
        }

        return new ClientConfig(propertiesPath, host, port, animations, themePreference, systemDarkDetector);
    }

    public synchronized void updateServerAddress(String newHost, int newPort) {
        String cleaned = cleanHost(newHost);
        if (cleaned.isEmpty()) {
            throw new IllegalArgumentException("Server host must not be empty.");
        }
        if (newPort < 1 || newPort > 65535) {
            throw new IllegalArgumentException("Port must be between 1 and 65535.");
        }
        this.host = cleaned;
        this.port = newPort;

        Properties props = loadPropertiesSafe();
        props.setProperty("host", cleaned);
        props.setProperty("port", Integer.toString(newPort));
        props.putIfAbsent("animations", animationsEnabled ? "on" : "off");
        props.putIfAbsent("theme", themePreference.getPropertyValue());
        writePropertiesQuietly(propertiesPath, props);
    }

    public synchronized void setThemePreference(ThemePreference preference) {
        ThemePreference target = preference == null ? ThemePreference.SYSTEM : preference;
        this.themePreference = target;

        Properties props = loadPropertiesSafe();
        props.putIfAbsent("host", host);
        props.putIfAbsent("port", Integer.toString(port));
        props.putIfAbsent("animations", animationsEnabled ? "on" : "off");
        props.setProperty("theme", target.getPropertyValue());
        writePropertiesQuietly(propertiesPath, props);
    }

    public ThemePreference getThemePreference() {
        return themePreference;
    }

    public String getHost() {
        return host;
    }

    public int getPort() {
        return port;
    }

    public boolean isAnimationsEnabled() {
        return animationsEnabled;
    }

    public boolean isDarkTheme() {
        return switch (themePreference) {
            case LIGHT -> false;
            case DARK -> true;
            case SYSTEM -> systemDarkDetector.getAsBoolean();
        };
    }

    public void setDarkTheme(boolean darkTheme) {
        setThemePreference(darkTheme ? ThemePreference.DARK : ThemePreference.LIGHT);
    }

    public Path getPropertiesPath() {
        return propertiesPath;
    }

    private Properties loadPropertiesSafe() {
        Properties props = new Properties();
        if (Files.isRegularFile(propertiesPath)) {
            try (InputStream in = Files.newInputStream(propertiesPath)) {
                props.load(in);
            } catch (IOException ignored) {
            }
        }
        return props;
    }

    private static boolean detectSystemDarkTheme() {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        if (!os.contains("win")) {
            return false;
        }
        Process process = null;
        try {
            process = new ProcessBuilder(
                    "reg",
                    "query",
                    "HKCU\\Software\\Microsoft\\Windows\\CurrentVersion\\Themes\\Personalize",
                    "/v",
                    "AppsUseLightTheme")
                    .redirectErrorStream(true)
                    .start();
            if (!process.waitFor(800, TimeUnit.MILLISECONDS)) {
                process.destroyForcibly();
                return false;
            }
            String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            return output.contains("0x0");
        } catch (IOException ex) {
            return false;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            return false;
        } finally {
            if (process != null) {
                process.destroy();
            }
        }
    }

    private static Path resolveDefaultPropertiesPath() {
        try {
            CodeSource codeSource = ClientConfig.class.getProtectionDomain().getCodeSource();
            if (codeSource != null && codeSource.getLocation() != null) {
                Path codePath = Path.of(codeSource.getLocation().toURI());
                if (Files.isRegularFile(codePath) && codePath.getParent() != null) {
                    return codePath.getParent().resolve(PROPERTIES_FILE);
                }
            }
        } catch (URISyntaxException | SecurityException ignored) {
        }
        return Path.of("").toAbsolutePath().normalize().resolve(PROPERTIES_FILE);
    }

    private static void writePropertiesQuietly(Path path, Properties props) {
        try {
            Path parent = path.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            try (OutputStream out = Files.newOutputStream(path)) {
                props.store(out, "i-Wish client configuration");
            }
        } catch (IOException ignored) {
        }
    }

    private static String cleanHost(String raw) {
        if (raw == null) {
            return DEFAULT_HOST;
        }
        String trimmed = raw.trim();
        return trimmed.isEmpty() ? DEFAULT_HOST : trimmed;
    }

    private static int parsePort(String raw, int fallback) {
        if (raw == null) {
            return fallback;
        }
        try {
            int parsed = Integer.parseInt(raw.trim());
            return (parsed >= 1 && parsed <= 65535) ? parsed : fallback;
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }
}
