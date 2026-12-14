package iwish.client.features.video.presentation;

import iwish.client.core.navigation.BackgroundTask;
import iwish.client.core.navigation.NavigationAware;
import iwish.client.core.navigation.Navigator;
import iwish.client.core.navigation.Screen;
import iwish.client.core.navigation.VideoScreenArgs;
import iwish.client.core.network.ServiceException;
import iwish.client.core.presentation.Motion;
import iwish.client.features.video.application.VideoFileValidator;
import iwish.client.features.video.application.VideoService;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

public final class SendVideoController implements NavigationAware<VideoScreenArgs> {

    private final Navigator navigator;
    private final VideoService videoService;
    private final VideoFileValidator validator = new VideoFileValidator();
    private final SendVideoState state = new SendVideoState();
    private VideoScreenArgs target;

    @FXML
    private VBox pageRoot;

    @FXML
    private Label itemTitleLabel;

    @FXML
    private Button chooseFileButton;

    @FXML
    private Label fileLabel;

    @FXML
    private Label progressStageLabel;

    @FXML
    private Label progressPercentLabel;

    @FXML
    private ProgressBar uploadProgressBar;

    @FXML
    private Label errorLabel;

    @FXML
    private Label statusLabel;

    @FXML
    private Button sendButton;

    public SendVideoController(Navigator navigator, VideoService videoService) {
        this.navigator = Objects.requireNonNull(navigator, "navigator");
        this.videoService = Objects.requireNonNull(videoService, "videoService");
    }

    @FXML
    private void initialize() {
        itemTitleLabel.textProperty().bind(state.itemTitleProperty());
        fileLabel.textProperty().bind(state.fileDescriptionProperty());
        uploadProgressBar.progressProperty().bind(state.progressProperty());
        if (progressStageLabel != null) {
            progressStageLabel.textProperty().bind(state.progressDetailProperty());
        }
        if (progressPercentLabel != null) {
            progressPercentLabel.textProperty().bind(state.progressPercentProperty());
        }
        state.uploadedProperty().addListener((obs, wasUploaded, nowUploaded) -> {
            if (Boolean.TRUE.equals(nowUploaded)) {
                if (!uploadProgressBar.getStyleClass().contains("upload-complete")) {
                    uploadProgressBar.getStyleClass().add("upload-complete");
                }
            } else {
                uploadProgressBar.getStyleClass().remove("upload-complete");
            }
        });
        errorLabel.textProperty().bind(state.errorTextProperty());
        statusLabel.textProperty().bind(state.statusTextProperty());

        chooseFileButton.disableProperty().bind(state.busyProperty().or(state.uploadedProperty()));
        sendButton.disableProperty().bind(
                state.selectedFileProperty().isNull().or(state.busyProperty()).or(state.uploadedProperty()));
        Motion.attachButtonEffects(chooseFileButton);
        Motion.attachButtonEffects(sendButton);
    }

    @Override
    public void onNavigated(VideoScreenArgs args) {
        this.target = args;
        if (args == null) {
            state.setTargetTitle("Gift Video");
            state.setFileError("No wish item selected for gift video upload.");
            return;
        }
        String subtitle = args.getTitle().isBlank()
                ? "i-Wish Desktop / Gift Video"
                : "i-Wish Desktop / Gift Video / " + args.getTitle();
        state.setTargetTitle(subtitle);
    }

    @FXML
    private void onChooseFileClicked(ActionEvent event) {
        if (state.busyProperty().get() || state.uploadedProperty().get()) {
            return;
        }
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Select Gift Video (MP4)");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("MP4 Videos (*.mp4)", "*.mp4"));
        File chosen = chooser.showOpenDialog(pageRoot == null || pageRoot.getScene() == null
                ? null : pageRoot.getScene().getWindow());
        if (chosen == null) {
            return;
        }
        Path path = chosen.toPath();
        String validationError = validator.validate(path);
        if (validationError != null) {
            state.setFileError(validationError);
            return;
        }
        state.setSelectedFile(path, formatSize(path));
    }

    @FXML
    private void onSendButtonClicked(ActionEvent event) {
        Path file = state.selectedFileProperty().get();
        if (target == null || file == null || state.busyProperty().get() || state.uploadedProperty().get()) {
            return;
        }
        state.startUpload();

        BackgroundTask.run("video-upload",
                () -> videoService.uploadVideo(target, file, progress ->
                        Platform.runLater(() -> state.updateUploadProgress(progress))),
                videoId -> {
                    state.markUploaded("Gift video sent! Thank you for making their wish special.");
                    navigator.playConfetti();
                },
                error -> state.markUploadFailed(extractMessage(error, "Could not upload the gift video.")));
    }

    @FXML
    private void onBackButtonClicked(ActionEvent event) {
        if (!navigator.back()) {
            navigator.show(Screen.NOTIFICATIONS);
        }
    }

    private static String formatSize(Path path) {
        try {
            long bytes = Files.size(path);
            if (bytes < 1024) {
                return bytes + " B";
            }
            double kb = bytes / 1024.0;
            if (kb < 1024.0) {
                return String.format("%.1f KB", kb);
            }
            return String.format("%.2f MB", kb / 1024.0);
        } catch (IOException ex) {
            return "Unknown size";
        }
    }

    private static String extractMessage(Throwable error, String fallback) {
        Throwable current = error;
        while (current != null) {
            if (current instanceof ServiceException serviceEx && serviceEx.getMessage() != null) {
                return serviceEx.getMessage();
            }
            current = current.getCause();
        }
        return fallback;
    }
}
