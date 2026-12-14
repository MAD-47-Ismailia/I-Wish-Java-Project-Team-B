package iwish.server.features.video.data;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import java.util.function.Consumer;

public final class VideoFileCleaner implements Consumer<String> {
    private final Path uploadsDirectory;

    public VideoFileCleaner(Path uploadsDirectory) {
        this.uploadsDirectory = Objects.requireNonNull(uploadsDirectory, "uploadsDirectory")
                .toAbsolutePath()
                .normalize();
    }

    @Override
    public void accept(String filePath) {
        if (filePath == null || filePath.isBlank()) {
            return;
        }
        try {
            Path target = Path.of(filePath).toAbsolutePath().normalize();
            if (target.startsWith(uploadsDirectory)) {
                Files.deleteIfExists(target);
            }
        } catch (IOException | RuntimeException ignored) {
        }
    }
}
