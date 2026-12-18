package iwish.client.core.presentation;

import java.util.Map;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.util.Duration;

/**
 * Turns each screen's small feedback line (fx:id errorLabel, infoLabel or statusLabel) into a large,
 * centred alert, so errors and confirmations can't be missed. Progress text ending in "..." stays inline.
 */
public final class FeedbackAlerts {

    private static final String[] FEEDBACK_IDS = {"errorLabel", "infoLabel", "statusLabel"};
    private static final Duration SUCCESS_AUTO_CLOSE = Duration.seconds(4);

    private static Alert current;

    private FeedbackAlerts() {
    }

    public static void attach(Map<String, Object> namespace, Parent screenRoot) {
        for (String id : FEEDBACK_IDS) {
            if (namespace.get(id) instanceof Label label) {
                label.textProperty().addListener((obs, oldText, text) -> onText(label, text, screenRoot));
            }
        }
    }

    static boolean isPopupWorthy(String text) {
        if (text == null || text.isBlank()) {
            return false;
        }
        String trimmed = text.strip();
        return !trimmed.endsWith("...") && !trimmed.endsWith("…");
    }

    static boolean isError(Label label) {
        return label.getStyleClass().stream().anyMatch(styleClass -> styleClass.contains("error"));
    }

    private static void onText(Label label, String text, Parent screenRoot) {
        if (!isPopupWorthy(text)) {
            label.setVisible(true);
            label.setManaged(true);
            return;
        }
        // Run after the controller has finished styling/showing the label, then take it over.
        Platform.runLater(() -> {
            if (!text.equals(label.getText()) || screenRoot.getScene() == null) {
                return;
            }
            label.setVisible(false);
            label.setManaged(false);
            show(screenRoot, text, isError(label));
        });
    }

    private static void show(Parent owner, String message, boolean error) {
        if (current != null && current.isShowing()) {
            current.close();
        }
        Alert alert = new Alert(error ? Alert.AlertType.ERROR : Alert.AlertType.INFORMATION);
        alert.setTitle(error ? "Something went wrong" : "Done");
        alert.setHeaderText(error ? "Something went wrong" : "All set");
        alert.setContentText(message);
        alert.setGraphic(null);
        alert.getButtonTypes().setAll(ButtonType.OK);
        DialogStyle.apply(alert, owner, false, ButtonType.OK);
        alert.getDialogPane().getStyleClass().add(error ? "feedback-alert-error" : "feedback-alert-success");
        alert.getDialogPane().setMinWidth(480);
        current = alert;
        alert.show();
        if (!error) {
            PauseTransition autoClose = new PauseTransition(SUCCESS_AUTO_CLOSE);
            autoClose.setOnFinished(done -> {
                if (alert.isShowing()) {
                    alert.close();
                }
            });
            autoClose.play();
        }
    }
}
