package iwish.client.features.video.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class VideoFileValidatorTest {

    @TempDir
    Path tempDir;

    private final VideoFileValidator validator = new VideoFileValidator();

    @Test
    void validate_nullOrMissing_returnsError() {
        assertEquals(VideoFileValidator.MSG_NO_FILE, validator.validate(null));
        assertEquals(VideoFileValidator.MSG_NOT_READABLE, validator.validate(tempDir.resolve("missing.mp4")));
    }

    @Test
    void validate_wrongExtension_returnsNotMp4() throws IOException {
        Path mov = tempDir.resolve("clip.mov");
        Files.write(mov, validMp4Bytes(32));

        assertEquals(VideoFileValidator.MSG_NOT_MP4, validator.validate(mov));
    }

    @Test
    void validate_emptyOrInvalidHeader_returnsError() throws IOException {
        Path empty = tempDir.resolve("empty.mp4");
        Files.write(empty, new byte[0]);
        assertEquals(VideoFileValidator.MSG_EMPTY, validator.validate(empty));

        Path fake = tempDir.resolve("fake.mp4");
        Files.write(fake, new byte[]{1, 2, 3, 4, 5, 6, 7, 8, 9});
        assertEquals(VideoFileValidator.MSG_NOT_MP4, validator.validate(fake));
    }

    @Test
    void validate_exceeding20Mb_returnsTooLarge() throws IOException {
        Path large = tempDir.resolve("large.mp4");
        try (RandomAccessFile raf = new RandomAccessFile(large.toFile(), "rw")) {
            raf.write(validMp4Bytes(16));
            raf.setLength((long) VideoFileValidator.MAX_SIZE_BYTES + 1);
        }

        assertEquals(VideoFileValidator.MSG_TOO_LARGE, validator.validate(large));
    }

    @Test
    void validate_validMp4_returnsNull() throws IOException {
        Path valid = tempDir.resolve("gift.MP4");
        Files.write(valid, validMp4Bytes(1024));

        assertNull(validator.validate(valid));
    }

    private static byte[] validMp4Bytes(int size) {
        byte[] bytes = new byte[size];
        bytes[4] = 'f';
        bytes[5] = 't';
        bytes[6] = 'y';
        bytes[7] = 'p';
        return bytes;
    }
}
