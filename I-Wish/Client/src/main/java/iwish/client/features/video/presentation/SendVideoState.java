package iwish.client.features.video.presentation;

import java.nio.file.Path;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

public final class SendVideoState {

    private final ObjectProperty<Path> selectedFile = new SimpleObjectProperty<>();
    private final StringProperty itemTitle = new SimpleStringProperty("Gift Video");
    private final StringProperty fileDescription = new SimpleStringProperty("No MP4 selected yet.");
    private final DoubleProperty progress = new SimpleDoubleProperty(0.0);
    private final StringProperty progressPercentText = new SimpleStringProperty("0%");
    private final StringProperty progressDetailText = new SimpleStringProperty("Choose an MP4 file to upload.");
    private final BooleanProperty busy = new SimpleBooleanProperty(false);
    private final BooleanProperty uploaded = new SimpleBooleanProperty(false);
    private final StringProperty statusText = new SimpleStringProperty("");
    private final StringProperty errorText = new SimpleStringProperty("");

    public void setTargetTitle(String title) {
        itemTitle.set(title == null || title.isBlank() ? "Gift Video" : title);
    }

    public void setSelectedFile(Path file, String sizeLabel) {
        selectedFile.set(file);
        if (file == null) {
            fileDescription.set("No MP4 selected yet.");
            progressDetailText.set("Choose an MP4 file to upload.");
        } else {
            Path name = file.getFileName();
            fileDescription.set((name == null ? file.toString() : name.toString()) + "  (" + sizeLabel + ")");
            progressDetailText.set("Ready to upload (" + sizeLabel + ")");
        }
        errorText.set("");
        statusText.set("");
        setProgressValue(0.0);
    }

    public void setFileError(String message) {
        selectedFile.set(null);
        fileDescription.set("No MP4 selected yet.");
        errorText.set(message == null ? "" : message);
        statusText.set("");
        progressDetailText.set("Choose a valid MP4 file to upload.");
        setProgressValue(0.0);
    }

    public void startUpload() {
        busy.set(true);
        errorText.set("");
        statusText.set("Uploading gift video...");
        progressDetailText.set("Starting upload...");
        setProgressValue(0.0);
    }

    public void updateUploadProgress(double value) {
        double clamped = Math.max(0.0, Math.min(1.0, value));
        setProgressValue(clamped);
        int percent = (int) Math.round(clamped * 100.0);
        progressDetailText.set("Uploading MP4 chunks... " + percent + "%");
    }

    public void markUploadFailed(String message) {
        busy.set(false);
        statusText.set("");
        errorText.set(message == null ? "" : message);
        progressDetailText.set("Upload failed. You can try again.");
    }

    public void markUploaded(String message) {
        busy.set(false);
        uploaded.set(true);
        setProgressValue(1.0);
        errorText.set("");
        statusText.set(message == null ? "" : message);
        progressDetailText.set("Upload complete!");
    }

    private void setProgressValue(double value) {
        double clamped = Math.max(0.0, Math.min(1.0, value));
        progress.set(clamped);
        progressPercentText.set(Math.round(clamped * 100.0) + "%");
    }

    public ObjectProperty<Path> selectedFileProperty() {
        return selectedFile;
    }

    public StringProperty itemTitleProperty() {
        return itemTitle;
    }

    public StringProperty fileDescriptionProperty() {
        return fileDescription;
    }

    public DoubleProperty progressProperty() {
        return progress;
    }

    public StringProperty progressPercentProperty() {
        return progressPercentText;
    }

    public StringProperty progressDetailProperty() {
        return progressDetailText;
    }

    public BooleanProperty busyProperty() {
        return busy;
    }

    public BooleanProperty uploadedProperty() {
        return uploaded;
    }

    public StringProperty statusTextProperty() {
        return statusText;
    }

    public StringProperty errorTextProperty() {
        return errorText;
    }
}
