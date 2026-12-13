package iwish.client.features.video.presentation;

import java.nio.file.Path;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

public final class VideoPlayerState {

    private final StringProperty title = new SimpleStringProperty("Gift Video");
    private final StringProperty statusText = new SimpleStringProperty("Downloading gift video...");
    private final StringProperty errorText = new SimpleStringProperty("");
    private final StringProperty timeText = new SimpleStringProperty("00:00 / 00:00");
    private final DoubleProperty downloadProgress = new SimpleDoubleProperty(0.0);
    private final BooleanProperty loading = new SimpleBooleanProperty(true);
    private final BooleanProperty playing = new SimpleBooleanProperty(false);
    private final BooleanProperty muted = new SimpleBooleanProperty(false);
    private final BooleanProperty ready = new SimpleBooleanProperty(false);
    private Path downloadedFile;

    public void beginDownload(String itemTitle) {
        title.set(itemTitle == null || itemTitle.isBlank() ? "Gift Video" : itemTitle);
        statusText.set("Downloading gift video...");
        errorText.set("");
        timeText.set("00:00 / 00:00");
        downloadProgress.set(0.0);
        loading.set(true);
        playing.set(false);
        muted.set(false);
        ready.set(false);
    }

    public void markReady(Path file) {
        this.downloadedFile = file;
        loading.set(false);
        ready.set(true);
        errorText.set("");
        statusText.set("");
    }

    public void markError(String message) {
        loading.set(false);
        ready.set(false);
        playing.set(false);
        statusText.set("");
        errorText.set(message == null ? "" : message);
    }

    public Path getDownloadedFile() {
        return downloadedFile;
    }

    public StringProperty titleProperty() {
        return title;
    }

    public StringProperty statusTextProperty() {
        return statusText;
    }

    public StringProperty errorTextProperty() {
        return errorText;
    }

    public StringProperty timeTextProperty() {
        return timeText;
    }

    public DoubleProperty downloadProgressProperty() {
        return downloadProgress;
    }

    public BooleanProperty loadingProperty() {
        return loading;
    }

    public BooleanProperty playingProperty() {
        return playing;
    }

    public BooleanProperty mutedProperty() {
        return muted;
    }

    public BooleanProperty readyProperty() {
        return ready;
    }
}
