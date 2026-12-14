package iwish.client.features.video.presentation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class VideoPlayerStateTest {

    @Test
    void downloadToReadyAndErrorTransitions_updateFlags() {
        VideoPlayerState state = new VideoPlayerState();

        state.beginDownload("Coffee Maker");
        assertEquals("Coffee Maker", state.titleProperty().get());
        assertTrue(state.loadingProperty().get());
        assertFalse(state.readyProperty().get());

        Path downloaded = Path.of("video.mp4");
        state.markReady(downloaded);
        assertFalse(state.loadingProperty().get());
        assertTrue(state.readyProperty().get());
        assertEquals(downloaded, state.getDownloadedFile());

        state.mutedProperty().set(true);
        assertTrue(state.mutedProperty().get());

        state.markError("Playback error");
        assertFalse(state.readyProperty().get());
        assertFalse(state.loadingProperty().get());
        assertEquals("Playback error", state.errorTextProperty().get());

        state.beginDownload("Retry Item");
        assertFalse(state.mutedProperty().get());
    }
}
