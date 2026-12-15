package iwish.client.features.auth.application;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class AvatarProcessorTest {

    private final AvatarProcessor processor = new AvatarProcessor();

    @Test
    void process_rectangularPng_cropsSquareAndFitsUnderLimit(@TempDir Path tempDir) throws Exception {
        Path source = tempDir.resolve("wide.png");
        BufferedImage img = new BufferedImage(320, 160, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setColor(new Color(255, 107, 129));
        g.fillRect(0, 0, 320, 160);
        g.dispose();
        ImageIO.write(img, "png", source.toFile());

        AvatarProcessor.Result result = processor.process(source);

        assertTrue(result.isSuccess());
        assertNotNull(result.getBytes());
        assertTrue(result.getBytes().length <= AvatarProcessor.MAX_OUTPUT_BYTES);

        BufferedImage decoded = ImageIO.read(new ByteArrayInputStream(result.getBytes()));
        assertNotNull(decoded);
        assertEquals(AvatarProcessor.TARGET_SIZE, decoded.getWidth());
        assertEquals(AvatarProcessor.TARGET_SIZE, decoded.getHeight());
    }

    @Test
    void process_nonImageRenamedToPng_returnsFailure(@TempDir Path tempDir) throws Exception {
        Path fake = tempDir.resolve("fake.png");
        Files.writeString(fake, "definitely not a png", StandardCharsets.UTF_8);

        AvatarProcessor.Result result = processor.process(fake);

        assertFalse(result.isSuccess());
        assertNull(result.getBytes());
        assertNotNull(result.getError());
    }
}
