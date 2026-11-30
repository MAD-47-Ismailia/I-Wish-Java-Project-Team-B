package iwish.server.core.ui;

import iwish.server.core.net.ServerCore;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;

/** Start/Stop screen. Starting and stopping touch Derby, so they run in a Task. */
public class ServerDashboardController {

    private final ServerCore core;

    @FXML private Label statusLabel;
    @FXML private Button startButton;
    @FXML private Button stopButton;

    public ServerDashboardController(ServerCore core) {
        this.core = core;
    }

    @FXML
    private void initialize() {
        showStatus();
    }

    @FXML
    private void onStartButtonClicked() {
        runInBackground("Starting...", true);
    }

    @FXML
    private void onStopButtonClicked() {
        runInBackground("Stopping...", false);
    }

    private void runInBackground(String message, boolean start) {
        statusLabel.setText(message);
        startButton.setDisable(true);
        stopButton.setDisable(true);

        Task<Void> task = new Task<>() {
            @Override
            protected Void call() throws Exception {
                if (start) {
                    core.start();
                } else {
                    core.stop();
                }
                return null;
            }
        };
        // Task callbacks already run on the JavaFX thread.
        task.setOnSucceeded(event -> showStatus());
        task.setOnFailed(event -> {
            showStatus();
            statusLabel.setText("Error: " + task.getException().getMessage());
        });
        Thread thread = new Thread(task, "server-start-stop");
        thread.setDaemon(true);
        thread.start();
    }

    private void showStatus() {
        boolean running = core.isRunning();
        statusLabel.setText(running ? "Running on port " + core.getPort() : "Stopped");
        startButton.setDisable(running);
        stopButton.setDisable(!running);
    }
}
