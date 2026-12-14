package iwish.client.features.video.presentation;

import iwish.client.core.navigation.BackgroundTask;
import iwish.client.core.navigation.NavigationAware;
import iwish.client.core.navigation.Navigator;
import iwish.client.core.navigation.Screen;
import iwish.client.core.navigation.ScreenLifecycle;
import iwish.client.core.navigation.VideoScreenArgs;
import iwish.client.core.network.ServiceException;
import iwish.client.core.presentation.Motion;
import iwish.client.features.video.application.VideoService;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Bounds;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javafx.scene.media.MediaView;
import javafx.util.Duration;

public final class VideoPlayerController implements NavigationAware<VideoScreenArgs>, ScreenLifecycle {

    private final Navigator navigator;
    private final VideoService videoService;
    private final VideoPlayerState state = new VideoPlayerState();
    private VideoScreenArgs currentArgs;
    private MediaPlayer mediaPlayer;

    @FXML
    private Label titleLabel;

    @FXML
    private StackPane videoContainer;

    @FXML
    private MediaView mediaView;

    @FXML
    private VBox loadingBox;

    @FXML
    private Label statusLabel;

    @FXML
    private ProgressBar downloadProgressBar;

    @FXML
    private VBox errorBox;

    @FXML
    private Label errorLabel;

    @FXML
    private Button retryButton;

    @FXML
    private Button playPauseButton;

    @FXML
    private Button muteButton;

    @FXML
    private Button replayButton;

    @FXML
    private Label timeLabel;

    public VideoPlayerController(Navigator navigator, VideoService videoService) {
        this.navigator = Objects.requireNonNull(navigator, "navigator");
        this.videoService = Objects.requireNonNull(videoService, "videoService");
    }

    @FXML
    private void initialize() {
        titleLabel.textProperty().bind(state.titleProperty());
        statusLabel.textProperty().bind(state.statusTextProperty());
        downloadProgressBar.progressProperty().bind(state.downloadProgressProperty());
        errorLabel.textProperty().bind(state.errorTextProperty());
        timeLabel.textProperty().bind(state.timeTextProperty());

        loadingBox.visibleProperty().bind(state.loadingProperty());
        loadingBox.managedProperty().bind(state.loadingProperty());
        errorBox.visibleProperty().bind(state.errorTextProperty().isNotEmpty());
        errorBox.managedProperty().bind(state.errorTextProperty().isNotEmpty());
        mediaView.setManaged(false);
        mediaView.visibleProperty().bind(state.readyProperty());

        playPauseButton.disableProperty().bind(state.readyProperty().not());
        muteButton.disableProperty().bind(state.readyProperty().not());
        replayButton.disableProperty().bind(state.readyProperty().not());
        playPauseButton.textProperty().bind(
                Bindings.when(state.playingProperty()).then("Pause").otherwise("Play Celebration Video"));
        muteButton.textProperty().bind(Bindings.when(state.mutedProperty()).then("Unmute").otherwise("Mute"));

        mediaView.fitWidthProperty().bind(Bindings.max(160.0, videoContainer.widthProperty().subtract(36.0)));
        mediaView.fitHeightProperty().bind(Bindings.max(160.0, videoContainer.heightProperty().subtract(36.0)));
        videoContainer.widthProperty().addListener((obs, oldW, newW) -> centerMediaView());
        videoContainer.heightProperty().addListener((obs, oldH, newH) -> centerMediaView());
        mediaView.boundsInLocalProperty().addListener((obs, oldB, newB) -> centerMediaView());

        Motion.attachButtonEffects(playPauseButton);
        Motion.attachButtonEffects(muteButton);
        Motion.attachButtonEffects(replayButton);
        Motion.attachButtonEffects(retryButton);
    }

    @Override
    public void onNavigated(VideoScreenArgs args) {
        this.currentArgs = args;
        loadVideo();
    }

    @FXML
    private void onRetryClicked(ActionEvent event) {
        loadVideo();
    }

    private void loadVideo() {
        disposePlayerAndTempFile();
        if (currentArgs == null) {
            state.markError("No gift video selected.");
            return;
        }
        state.beginDownload(currentArgs.getTitle().isBlank() ? "Gift Video" : currentArgs.getTitle());
        BackgroundTask.run("video-download",
                () -> videoService.downloadVideo(currentArgs, progress ->
                        Platform.runLater(() -> state.downloadProgressProperty().set(progress))),
                this::startPlayback,
                error -> state.markError(extractMessage(error, "Could not load the gift video.")));
    }

    private void startPlayback(Path videoFile) {
        disposePlayerOnly();
        try {
            Media media = new Media(videoFile.toUri().toString());
            MediaPlayer player = new MediaPlayer(media);
            this.mediaPlayer = player;
            mediaView.setMediaPlayer(player);
            player.muteProperty().bind(state.mutedProperty());

            player.setOnReady(() -> {
                state.markReady(videoFile);
                updateTimeText(Duration.ZERO, player.getTotalDuration());
            });
            player.currentTimeProperty().addListener((obs, oldTime, newTime) ->
                    updateTimeText(newTime, player.getTotalDuration()));
            player.setOnEndOfMedia(() -> {
                player.pause();
                state.playingProperty().set(false);
            });
            player.setOnError(() -> {
                Throwable mediaError = player.getError();
                String reason = mediaError != null && mediaError.getMessage() != null && !mediaError.getMessage().isBlank()
                        ? "Could not play this gift video: " + mediaError.getMessage()
                        : "Could not play this gift video.";
                state.markError(reason);
                disposePlayerOnly();
            });
        } catch (RuntimeException ex) {
            state.markError("Could not play this gift video.");
            disposePlayerAndTempFile();
        }
    }

    private void centerMediaView() {
        if (mediaView == null || videoContainer == null) {
            return;
        }
        Bounds bounds = mediaView.getBoundsInLocal();
        mediaView.setLayoutX(Math.max(16.0, (videoContainer.getWidth() - bounds.getWidth()) / 2.0));
        mediaView.setLayoutY(Math.max(16.0, (videoContainer.getHeight() - bounds.getHeight()) / 2.0));
    }

    @FXML
    private void onPlayPauseClicked(ActionEvent event) {
        if (mediaPlayer == null || !state.readyProperty().get()) {
            return;
        }
        if (state.playingProperty().get()) {
            mediaPlayer.pause();
            state.playingProperty().set(false);
        } else {
            Duration total = mediaPlayer.getTotalDuration();
            if (total != null && mediaPlayer.getCurrentTime().greaterThanOrEqualTo(total)) {
                mediaPlayer.seek(Duration.ZERO);
            }
            mediaPlayer.play();
            state.playingProperty().set(true);
        }
    }

    @FXML
    private void onMuteClicked(ActionEvent event) {
        if (!state.readyProperty().get()) {
            return;
        }
        state.mutedProperty().set(!state.mutedProperty().get());
    }

    @FXML
    private void onReplayClicked(ActionEvent event) {
        if (mediaPlayer == null || !state.readyProperty().get()) {
            return;
        }
        mediaPlayer.seek(Duration.ZERO);
        mediaPlayer.play();
        state.playingProperty().set(true);
    }

    @FXML
    private void onBackButtonClicked(ActionEvent event) {
        disposePlayerAndTempFile();
        if (!navigator.back()) {
            navigator.show(Screen.NOTIFICATIONS);
        }
    }

    @Override
    public void onLeave() {
        disposePlayerAndTempFile();
    }

    private void disposePlayerOnly() {
        if (mediaView != null) {
            mediaView.setMediaPlayer(null);
        }
        if (mediaPlayer != null) {
            mediaPlayer.muteProperty().unbind();
            mediaPlayer.stop();
            mediaPlayer.dispose();
            mediaPlayer = null;
        }
        state.playingProperty().set(false);
    }

    private void disposePlayerAndTempFile() {
        disposePlayerOnly();
        Path file = state.getDownloadedFile();
        if (file != null) {
            try {
                Files.deleteIfExists(file);
            } catch (IOException ignored) {
            }
        }
    }

    private void updateTimeText(Duration current, Duration total) {
        state.timeTextProperty().set(formatDuration(current) + " / " + formatDuration(total));
    }

    private static String formatDuration(Duration duration) {
        if (duration == null || duration.isUnknown() || duration.isIndefinite()) {
            return "00:00";
        }
        long totalSeconds = Math.max(0L, Math.round(duration.toSeconds()));
        long minutes = totalSeconds / 60;
        long seconds = totalSeconds % 60;
        return String.format("%02d:%02d", minutes, seconds);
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
