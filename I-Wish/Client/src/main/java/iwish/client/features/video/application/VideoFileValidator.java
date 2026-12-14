package iwish.client.features.video.application;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.SeekableByteChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Locale;

public final class VideoFileValidator {

    public static final int MAX_SIZE_BYTES = 20 * 1024 * 1024;
    public static final int CHUNK_SIZE_BYTES = 64 * 1024;

    public static final String MSG_NO_FILE = "Please choose an MP4 video file.";
    public static final String MSG_NOT_READABLE = "The selected video file cannot be read.";
    public static final String MSG_EMPTY = "The selected video file is empty.";
    public static final String MSG_TOO_LARGE = "Video must be 20 MB or smaller.";
    public static final String MSG_NOT_MP4 = "Only MP4 video files are supported.";

    public String validate(Path file) {
        if (file == null) {
            return MSG_NO_FILE;
        }
        if (!Files.isRegularFile(file) || !Files.isReadable(file)) {
            return MSG_NOT_READABLE;
        }
        Path fileNamePath = file.getFileName();
        String fileName = fileNamePath == null ? "" : fileNamePath.toString().toLowerCase(Locale.ROOT);
        if (!fileName.endsWith(".mp4")) {
            return MSG_NOT_MP4;
        }
        try {
            long size = Files.size(file);
            if (size <= 0) {
                return MSG_EMPTY;
            }
            if (size > MAX_SIZE_BYTES) {
                return MSG_TOO_LARGE;
            }
            if (!hasMp4Signature(file)) {
                return MSG_NOT_MP4;
            }
            return null;
        } catch (IOException ex) {
            return MSG_NOT_READABLE;
        }
    }

    private static boolean hasMp4Signature(Path file) throws IOException {
        byte[] header = new byte[8];
        try (SeekableByteChannel channel = Files.newByteChannel(file, StandardOpenOption.READ)) {
            if (channel.read(ByteBuffer.wrap(header)) < 8) {
                return false;
            }
        }
        return header[4] == 'f'
                && header[5] == 't'
                && header[6] == 'y'
                && header[7] == 'p';
    }
}
