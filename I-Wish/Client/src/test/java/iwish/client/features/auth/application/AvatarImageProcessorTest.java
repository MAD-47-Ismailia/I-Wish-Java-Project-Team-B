package iwish.client.features.auth.application;

import static org.junit.jupiter.api.Assertions.*;

import iwish.common.auth.AvatarRules;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class AvatarImageProcessorTest {

    private final AvatarImageProcessor processor = new AvatarImageProcessor();

    @Test
    void process_largePhoto_cropsSquareScalesToTargetAndFitsUnderMaxBytes(@TempDir Path tempDir) throws Exception {
        Path source = tempDir.resolve("large.png");
        BufferedImage img = new BufferedImage(600, 400, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setPaint(new GradientPaint(0, 0, Color.MAGENTA, 600, 400, Color.ORANGE));
        g.fillRect(0, 0, 600, 400);
        g.dispose();
        ImageIO.write(img, "png", source.toFile());

        byte[] output = processor.process(source);

        assertNotNull(output);
        assertTrue(output.length > 0 && output.length <= AvatarRules.MAX_BYTES);

        BufferedImage decoded = ImageIO.read(new ByteArrayInputStream(output));
        assertNotNull(decoded);
        assertEquals(AvatarRules.TARGET_SIZE, decoded.getWidth());
        assertEquals(AvatarRules.TARGET_SIZE, decoded.getHeight());
    }

    @Test
    void process_nonImageFile_throwsIllegalArgumentException(@TempDir Path tempDir) throws Exception {
        Path invalid = tempDir.resolve("not_an_image.png");
        Files.writeString(invalid, "plain text pretending to be png", StandardCharsets.UTF_8);

        assertThrows(IllegalArgumentException.class, () -> processor.process(invalid));
    }
}
