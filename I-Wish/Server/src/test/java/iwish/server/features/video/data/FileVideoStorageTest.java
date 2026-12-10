package iwish.server.features.video.data;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FileVideoStorageTest {
    @TempDir
    Path tempDir;

    @Test
    void appendsChunksAndFinalizesValidMp4() throws IOException {
        FileVideoStorage storage = new FileVideoStorage(tempDir);
        byte[] part1 = new byte[] {0, 0, 0, 24, 'f', 't', 'y', 'p'};
        byte[] part2 = new byte[] {'i', 's', 'o', 'm', 1, 2, 3, 4};

        storage.appendTempChunk("upload-1", part1);
        storage.appendTempChunk("upload-1", part2);

        String savedPath = storage.finalizeMp4("upload-1", part1.length + part2.length);
        Path finalFile = Path.of(savedPath);

        assertTrue(Files.exists(finalFile));
        assertTrue(savedPath.endsWith(".mp4"));
        assertFalse(Files.exists(tempDir.resolve("upload-1.part")));
        assertEquals(16, Files.size(finalFile));

        byte[] expected = new byte[16];
        System.arraycopy(part1, 0, expected, 0, part1.length);
        System.arraycopy(part2, 0, expected, part1.length, part2.length);
        assertArrayEquals(expected, Files.readAllBytes(finalFile));
        assertArrayEquals(expected, storage.readVideo(savedPath));
    }

    @Test
    void deletesTempFileOnExplicitCleanupAndRejectsExternalRead() throws IOException {
        FileVideoStorage storage = new FileVideoStorage(tempDir);
        storage.appendTempChunk("upload-cancel", new byte[] {1, 2, 3});
        assertTrue(Files.exists(tempDir.resolve("upload-cancel.part")));

        storage.deleteTemp("upload-cancel");
        assertFalse(Files.exists(tempDir.resolve("upload-cancel.part")));
        assertThrows(
                IllegalArgumentException.class,
                () -> storage.readVideo(tempDir.getParent().resolve("outside.mp4").toString()));
    }

    @Test
    void rejectsInvalidMp4AndDeletesTempFile() throws IOException {
        FileVideoStorage storage = new FileVideoStorage(tempDir);
        byte[] badBytes = new byte[] {'n', 'o', 't', '-', 'm', 'p', '4', '!'};
        storage.appendTempChunk("upload-bad", badBytes);

        assertThrows(IOException.class, () -> storage.finalizeMp4("upload-bad", badBytes.length));
        assertFalse(Files.exists(tempDir.resolve("upload-bad.part")));
    }

    @Test
    void rejectsSizeMismatchAndPathTraversalIds() throws IOException {
        FileVideoStorage storage = new FileVideoStorage(tempDir);
        byte[] validHeader = new byte[] {0, 0, 0, 24, 'f', 't', 'y', 'p'};
        storage.appendTempChunk("upload-size", validHeader);

        assertThrows(IOException.class, () -> storage.finalizeMp4("upload-size", 99));
        assertFalse(Files.exists(tempDir.resolve("upload-size.part")));

        assertThrows(IllegalArgumentException.class, () -> storage.appendTempChunk("../escape", validHeader));
        assertThrows(IllegalArgumentException.class, () -> storage.appendTempChunk("   ", validHeader));
        assertThrows(IllegalArgumentException.class, () -> storage.appendTempChunk("ok", new byte[0]));
    }
}
