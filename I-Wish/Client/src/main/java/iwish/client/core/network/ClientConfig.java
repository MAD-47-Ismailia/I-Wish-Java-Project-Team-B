package iwish.client.core.network;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.CodeSource;
import java.util.Objects;
import java.util.Properties;

public final class ClientConfig {

    public static final String DEFAULT_HOST = "localhost";
    public static final int DEFAULT_PORT = 5005;
    public static final int MAX_FRAME_BYTES = 1_048_576;
    public static final long REQUEST_TIMEOUT_MS = 5_000L;
    public static final int CONNECT_TIMEOUT_MS = 5_000;
    public static final String OBJECT_INPUT_FILTER =
            "maxdepth=10;maxbytes=1048576;maxarray=65536;iwish.common.**;java.lang.*;java.math.*;java.time.*;java.util.*;!*";

    private static final String PROPERTIES_FILE = "client.properties";

    private final Path propertiesPath;
    private volatile String host;
    private volatile int port;
    private volatile boolean animationsEnabled;
    private volatile boolean darkTheme;

    private ClientConfig(Path propertiesPath, String host, int port, boolean animationsEnabled, boolean darkTheme) {
        this.propertiesPath = Objects.requireNonNull(propertiesPath, "propertiesPath");
        this.host = host;
        this.port = port;
        this.animationsEnabled = animationsEnabled;
        this.darkTheme = darkTheme;
    }

  
    public static ClientConfig load(String[] args) {
        return loadFrom(resolveDefaultPropertiesPath(), args);
    }

    public static ClientConfig loadFrom(Path propertiesPath, String[] args) {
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
            props.setProperty("theme", "light");
            writePropertiesQuietly(propertiesPath, props);
        }

        String host = cleanHost(props.getProperty("host", DEFAULT_HOST));
        int port = parsePort(props.getProperty("port", Integer.toString(DEFAULT_PORT)), DEFAULT_PORT);
        boolean animations = !"off".equalsIgnoreCase(props.getProperty("animations", "on").trim());
        boolean darkTheme = "dark".equalsIgnoreCase(props.getProperty("theme", "light").trim());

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
                    darkTheme = "dark".equalsIgnoreCase(arg.substring("--theme=".length()).trim());
                }
            }
        }

        return new ClientConfig(propertiesPath, host, port, animations, darkTheme);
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

        Properties props = new Properties();
        if (Files.isRegularFile(propertiesPath)) {
            try (InputStream in = Files.newInputStream(propertiesPath)) {
                props.load(in);
            } catch (IOException ignored) {
            }
        }
        props.setProperty("host", cleaned);
        props.setProperty("port", Integer.toString(newPort));
        props.putIfAbsent("animations", animationsEnabled ? "on" : "off");
        props.putIfAbsent("theme", darkTheme ? "dark" : "light");
        writePropertiesQuietly(propertiesPath, props);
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
        return darkTheme;
    }

    public void setDarkTheme(boolean darkTheme) {
        this.darkTheme = darkTheme;
    }

    public Path getPropertiesPath() {
        return propertiesPath;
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
