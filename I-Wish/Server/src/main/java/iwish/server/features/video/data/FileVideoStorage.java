package iwish.server.features.video.data;

import iwish.server.features.video.domain.VideoStorage;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.SeekableByteChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Objects;
import java.util.UUID;

public class FileVideoStorage implements VideoStorage {
    private final Path uploadsDirectory;

    public FileVideoStorage(Path uploadsDirectory) throws IOException {
        this.uploadsDirectory = Objects.requireNonNull(uploadsDirectory, "uploadsDirectory must not be null")
                .toAbsolutePath()
                .normalize();
        Files.createDirectories(this.uploadsDirectory);
    }

    @Override
    public void appendTempChunk(String uploadId, byte[] data) throws IOException {
        if (data == null || data.length == 0) {
            throw new IllegalArgumentException("Chunk data must not be empty");
        }
        Path tempFile = tempPath(uploadId);
        Files.write(tempFile, data, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    }

    @Override
    public String finalizeMp4(String uploadId, int expectedBytes) throws IOException {
        if (expectedBytes <= 0) {
            throw new IllegalArgumentException("expectedBytes must be positive");
        }
        Path tempFile = tempPath(uploadId);
        if (!Files.exists(tempFile)) {
            throw new IOException("Upload temp file does not exist");
        }
        if (Files.size(tempFile) != expectedBytes) {
            Files.deleteIfExists(tempFile);
            throw new IOException("Uploaded size mismatch");
        }
        if (!hasMp4Signature(tempFile)) {
            Files.deleteIfExists(tempFile);
            throw new IOException("File is not a valid MP4");
        }
        String fileName = UUID.randomUUID() + ".mp4";
        Path targetFile = uploadsDirectory.resolve(fileName);
        Files.move(tempFile, targetFile);
        return targetFile.toString();
    }

    @Override
    public byte[] readVideo(String filePath) throws IOException {
        return Files.readAllBytes(resolveExistingVideo(filePath));
    }

    @Override
    public byte[] readChunk(String filePath, long offset, int length) throws IOException {
        if (offset < 0 || length < 0) {
            throw new IllegalArgumentException("offset and length must be non-negative");
        }
        Path resolvedPath = resolveExistingVideo(filePath);
        long size = Files.size(resolvedPath);
        if (offset >= size || length == 0) {
            return new byte[0];
        }
        int toRead = (int) Math.min(length, size - offset);
        ByteBuffer buffer = ByteBuffer.allocate(toRead);
        try (SeekableByteChannel channel = Files.newByteChannel(resolvedPath, StandardOpenOption.READ)) {
            channel.position(offset);
            while (buffer.hasRemaining() && channel.read(buffer) != -1) {
            }
        }
        buffer.flip();
        byte[] chunk = new byte[buffer.remaining()];
        buffer.get(chunk);
        return chunk;
    }

    private Path resolveExistingVideo(String filePath) throws IOException {
        if (filePath == null || filePath.isBlank()) {
            throw new IllegalArgumentException("filePath must not be empty");
        }
        Path resolvedPath = Path.of(filePath).toAbsolutePath().normalize();
        if (!resolvedPath.startsWith(uploadsDirectory)) {
            throw new IllegalArgumentException("Video path outside uploads directory");
        }
        if (!Files.exists(resolvedPath)) {
            throw new IOException("Video file does not exist");
        }
        return resolvedPath;
    }

    @Override
    public void deleteTemp(String uploadId) throws IOException {
        Files.deleteIfExists(tempPath(uploadId));
    }

    private boolean hasMp4Signature(Path file) throws IOException {
        byte[] headerBytes = new byte[8];
        try (SeekableByteChannel channel = Files.newByteChannel(file, StandardOpenOption.READ)) {
            if (channel.read(ByteBuffer.wrap(headerBytes)) < 8) {
                return false;
            }
        }
        // Bytes 4..7 must be ASCII "ftyp" for ISO Base Media / MP4 containers
        return headerBytes[4] == 'f'
                && headerBytes[5] == 't'
                && headerBytes[6] == 'y'
                && headerBytes[7] == 'p';
    }

    private Path tempPath(String uploadId) {
        if (uploadId == null || uploadId.isBlank() || !uploadId.matches("[A-Za-z0-9_-]+")) {
            throw new IllegalArgumentException("Invalid uploadId");
        }
        return uploadsDirectory.resolve(uploadId + ".part");
    }
}
