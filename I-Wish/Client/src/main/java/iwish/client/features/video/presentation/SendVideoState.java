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
        } else {
            Path name = file.getFileName();
            fileDescription.set((name == null ? file.toString() : name.toString()) + "  (" + sizeLabel + ")");
        }
        errorText.set("");
        statusText.set("");
        progress.set(0.0);
    }

    public void setFileError(String message) {
        selectedFile.set(null);
        fileDescription.set("No MP4 selected yet.");
        errorText.set(message == null ? "" : message);
        statusText.set("");
        progress.set(0.0);
    }

    public void markUploaded(String message) {
        uploaded.set(true);
        progress.set(1.0);
        errorText.set("");
        statusText.set(message == null ? "" : message);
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
