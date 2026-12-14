package iwish.server;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Properties;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;

public final class ServerConfig {

    public static final int DEFAULT_PORT = 5005;
    public static final int MAX_FRAME_BYTES = 1_048_576;
    public static final String OBJECT_INPUT_FILTER =
            "maxdepth=10;maxbytes=1048576;maxarray=65536;iwish.common.**;java.lang.*;java.math.*;java.time.*;java.util.*;!*";

    private final int port;
    private final Path workingDirectory;
    private final Path databasePath;
    private final Path chatsDirectory;
    private final Path uploadsDirectory;

 
    public ServerConfig() {
        this(DEFAULT_PORT, Path.of("").toAbsolutePath().normalize());
    }

  
    public ServerConfig(int port, Path workingDirectory) {
        if (port < 0 || port > 65535) {
            throw new IllegalArgumentException("Port out of range: " + port);
        }
        this.port = port;
        this.workingDirectory = Objects.requireNonNull(workingDirectory, "workingDirectory").toAbsolutePath().normalize();
        this.databasePath = this.workingDirectory.resolve("data").resolve("iwish-db");
        this.chatsDirectory = this.workingDirectory.resolve("chats");
        this.uploadsDirectory = this.workingDirectory.resolve("uploads");
    }

   
    public void ensureDirectories() {
        try {
            Files.createDirectories(chatsDirectory);
            Files.createDirectories(uploadsDirectory);
            Path dbParent = databasePath.getParent();
            if (dbParent != null) {
                Files.createDirectories(dbParent);
            }
        } catch (IOException ex) {
            throw new UncheckedIOException("Failed to create server runtime directories", ex);
        }
    }
    public static final String ADMIN_FILE_NAME = "admin.properties";

    public record AdminCredentials(String fullName, String email, String password) {
    }

    public AdminCredentials loadAdminCredentials() {
        Path file = workingDirectory.resolve(ADMIN_FILE_NAME);
        if (!Files.isRegularFile(file)) {
            throw new IllegalStateException("Missing admin file: " + file
                    + "\nCreate it with admin.fullName, admin.email and admin.password.");
        }
        Properties props = new Properties();
        try (var reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            props.load(reader);
        } catch (IOException ex) {
            throw new UncheckedIOException("Failed to read " + file, ex);
        }
        String fullName = props.getProperty("admin.fullName", "Server Admin").trim();
        String email = props.getProperty("admin.email", "").trim().toLowerCase(Locale.ROOT);
        String password = props.getProperty("admin.password", "");
        if (email.isEmpty() || !email.contains("@")) {
            throw new IllegalStateException("admin.email in " + file + " is missing or invalid.");
        }
        if (password.length() < 8) {
            throw new IllegalStateException("admin.password in " + file + " must be at least 8 characters.");
        }
        return new AdminCredentials(fullName, email, password);
    }
    public int getPort() {
        return port;
    }

    public Path getWorkingDirectory() {
        return workingDirectory;
    }

    public Path getDatabasePath() {
        return databasePath;
    }

    public Path getChatsDirectory() {
        return chatsDirectory;
    }

    public Path getUploadsDirectory() {
        return uploadsDirectory;
    }
}
