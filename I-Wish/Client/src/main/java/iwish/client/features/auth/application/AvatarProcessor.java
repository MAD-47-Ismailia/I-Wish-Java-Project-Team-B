package iwish.client.features.auth.application;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Iterator;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;

/**
 * Center-crops, scales (128x128), and JPEG-compresses optional profile pictures
 * so they always fit within the protocol's 65,536-byte array limit.
 */
public final class AvatarProcessor {

    public static final int TARGET_SIZE = 128;
    public static final int MAX_OUTPUT_BYTES = 60_000;
    private static final float INITIAL_QUALITY = 0.8f;
    private static final float MIN_QUALITY = 0.2f;
    private static final float QUALITY_STEP = 0.1f;

    private final AuthValidator validator;

    public AvatarProcessor() {
        this(new AuthValidator());
    }

    public AvatarProcessor(AuthValidator validator) {
        this.validator = validator;
    }

    public Result process(File file) {
        if (file == null) {
            return Result.failure(AuthValidator.MSG_AVATAR);
        }
        return process(file.toPath());
    }

    public Result process(Path path) {
        String validationError = validator.validateAvatar(path);
        if (validationError != null) {
            return Result.failure(validationError);
        }
        try {
            BufferedImage source = ImageIO.read(path.toFile());
            if (source == null) {
                return Result.failure(AuthValidator.MSG_AVATAR);
            }

            int cropSize = Math.min(source.getWidth(), source.getHeight());
            int x = (source.getWidth() - cropSize) / 2;
            int y = (source.getHeight() - cropSize) / 2;
            BufferedImage square = source.getSubimage(x, y, cropSize, cropSize);

            // Paint onto an opaque RGB canvas so transparent PNG pixels do not turn black in JPEG.
            BufferedImage scaled = new BufferedImage(TARGET_SIZE, TARGET_SIZE, BufferedImage.TYPE_INT_RGB);
            Graphics2D g2d = scaled.createGraphics();
            try {
                g2d.setColor(Color.WHITE);
                g2d.fillRect(0, 0, TARGET_SIZE, TARGET_SIZE);
                g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
                g2d.drawImage(square, 0, 0, TARGET_SIZE, TARGET_SIZE, null);
            } finally {
                g2d.dispose();
            }

            // Protocol allows maxarray=65536; step JPEG quality down until the image fits under 60,000 bytes.
            for (float quality = INITIAL_QUALITY; quality >= MIN_QUALITY - 0.001f; quality -= QUALITY_STEP) {
                byte[] encoded = encodeJpeg(scaled, Math.max(quality, MIN_QUALITY));
                if (encoded.length <= MAX_OUTPUT_BYTES) {
                    return Result.success(encoded);
                }
            }
            return Result.failure("Image could not be compressed under 60 KB. Choose another photo.");
        } catch (IOException ex) {
            return Result.failure(AuthValidator.MSG_AVATAR);
        }
    }

    private static byte[] encodeJpeg(BufferedImage image, float quality) throws IOException {
        Iterator<ImageWriter> writers = ImageIO.getImageWritersByFormatName("jpeg");
        if (!writers.hasNext()) {
            throw new IllegalStateException("No JPEG ImageWriter available");
        }
        ImageWriter writer = writers.next();
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (ImageOutputStream ios = ImageIO.createImageOutputStream(baos)) {
            writer.setOutput(ios);
            ImageWriteParam param = writer.getDefaultWriteParam();
            if (param.canWriteCompressed()) {
                param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
                param.setCompressionQuality(quality);
            }
            writer.write(null, new IIOImage(image, null, null), param);
        } finally {
            writer.dispose();
        }
        return baos.toByteArray();
    }

    public static final class Result {
        private final byte[] bytes;
        private final String error;

        private Result(byte[] bytes, String error) {
            this.bytes = bytes;
            this.error = error;
        }

        public static Result success(byte[] bytes) {
            return new Result(bytes, null);
        }

        public static Result failure(String error) {
            return new Result(null, error);
        }

        public boolean isSuccess() {
            return error == null;
        }

        public byte[] getBytes() {
            return bytes;
        }

        public String getError() {
            return error;
        }
    }
}
