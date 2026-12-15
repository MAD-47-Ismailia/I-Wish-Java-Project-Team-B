package iwish.client.features.video.presentation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class SendVideoStateTest {

    @Test
    void selectedFileAndUploadTransitions_updateProperties() {
        SendVideoState state = new SendVideoState();

        state.setTargetTitle("Wireless Headphones");
        assertEquals("Wireless Headphones", state.itemTitleProperty().get());

        Path clip = Path.of("gift.mp4");
        state.setSelectedFile(clip, "1.20 MB");
        assertEquals(clip, state.selectedFileProperty().get());
        assertEquals("gift.mp4  (" + "1.20 MB)", state.fileDescriptionProperty().get());
        assertEquals("0%", state.progressPercentProperty().get());
        assertEquals("Ready to upload (1.20 MB)", state.progressDetailProperty().get());
        assertEquals("", state.errorTextProperty().get());

        state.startUpload();
        state.updateUploadProgress(0.5);
        assertEquals("50%", state.progressPercentProperty().get());
        assertEquals("Uploading MP4 chunks... 50%", state.progressDetailProperty().get());

        state.markUploaded("Sent!");
        assertTrue(state.uploadedProperty().get());
        assertEquals(1.0, state.progressProperty().get(), 0.0001);
        assertEquals("100%", state.progressPercentProperty().get());
        assertEquals("Upload complete!", state.progressDetailProperty().get());
        assertEquals("Sent!", state.statusTextProperty().get());
    }

    @Test
    void setFileError_clearsSelectionAndShowsError() {
        SendVideoState state = new SendVideoState();
        state.setSelectedFile(Path.of("gift.mp4"), "10 KB");

        state.setFileError("Only MP4 video files are supported.");

        assertNull(state.selectedFileProperty().get());
        assertEquals("No MP4 selected yet.", state.fileDescriptionProperty().get());
        assertEquals("Only MP4 video files are supported.", state.errorTextProperty().get());
    }
}
