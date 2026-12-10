package iwish.server;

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
