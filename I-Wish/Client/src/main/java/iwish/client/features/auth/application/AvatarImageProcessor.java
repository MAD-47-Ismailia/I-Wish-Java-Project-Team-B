package iwish.client.features.auth.application;

import iwish.common.auth.AvatarRules;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Iterator;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;

public final class AvatarImageProcessor {

    private static final long MAX_SOURCE_BYTES = 5L * 1024 * 1024;
    private static final float INITIAL_JPEG_QUALITY = 0.85f;
    private static final float MIN_JPEG_QUALITY = 0.20f;
    private static final float QUALITY_STEP = 0.10f;

    public byte[] process(File file) throws IOException {
        if (file == null) {
            throw new IllegalArgumentException("Choose a PNG or JPG image.");
        }
        return process(file.toPath());
    }

    public byte[] process(Path path) throws IOException {
        if (path == null || !Files.isRegularFile(path)) {
            throw new IllegalArgumentException("Selected image file does not exist.");
        }
        long fileSize = Files.size(path);
        if (fileSize <= 0 || fileSize > MAX_SOURCE_BYTES) {
            throw new IllegalArgumentException("Choose an image file up to 5 MB.");
        }

        BufferedImage source = ImageIO.read(path.toFile());
        if (source == null || source.getWidth() <= 0 || source.getHeight() <= 0) {
            throw new IllegalArgumentException("Selected file is not a valid PNG or JPG image.");
        }

        int cropSize = Math.min(source.getWidth(), source.getHeight());
        int x = (source.getWidth() - cropSize) / 2;
        int y = (source.getHeight() - cropSize) / 2;
        BufferedImage square = source.getSubimage(x, y, cropSize, cropSize);

        BufferedImage scaledArgb = scaleImage(square, BufferedImage.TYPE_INT_ARGB, false);
        byte[] pngBytes = encodePng(scaledArgb);
        if (pngBytes.length <= AvatarRules.MAX_BYTES) {
            return pngBytes;
        }

        BufferedImage scaledRgb = scaleImage(square, BufferedImage.TYPE_INT_RGB, true);
        for (float q = INITIAL_JPEG_QUALITY; q >= MIN_JPEG_QUALITY - 0.001f; q -= QUALITY_STEP) {
            byte[] jpegBytes = encodeJpeg(scaledRgb, Math.max(q, MIN_JPEG_QUALITY));
            if (jpegBytes.length <= AvatarRules.MAX_BYTES) {
                return jpegBytes;
            }
        }
        throw new IllegalArgumentException("Image could not be compressed under 64 KB. Choose another photo.");
    }

    private static BufferedImage scaleImage(BufferedImage square, int imageType, boolean fillWhite) {
        BufferedImage scaled = new BufferedImage(AvatarRules.TARGET_SIZE, AvatarRules.TARGET_SIZE, imageType);
        Graphics2D g2d = scaled.createGraphics();
        try {
            if (fillWhite) {
                g2d.setColor(Color.WHITE);
                g2d.fillRect(0, 0, AvatarRules.TARGET_SIZE, AvatarRules.TARGET_SIZE);
            }
            g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g2d.drawImage(square, 0, 0, AvatarRules.TARGET_SIZE, AvatarRules.TARGET_SIZE, null);
        } finally {
            g2d.dispose();
        }
        return scaled;
    }

    private static byte[] encodePng(BufferedImage image) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        if (!ImageIO.write(image, "png", baos)) {
            throw new IllegalStateException("No PNG ImageWriter available");
        }
        return baos.toByteArray();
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
}
