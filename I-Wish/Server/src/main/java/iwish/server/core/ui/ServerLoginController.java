package iwish.server.core.ui;

import iwish.server.features.auth.application.ServerAdminAuthService;
import iwish.server.features.auth.application.ServerAdminAuthService.LockedException;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

public final class ServerLoginController {

    @FXML private TextField emailField;
    @FXML private PasswordField passwordField;
    @FXML private TextField passwordTextField;
    @FXML private CheckBox showPasswordCheckBox;
    @FXML private Label errorLabel;
    @FXML private Button loginButton;

    private ServerAdminAuthService authService;
    private Runnable onSuccess;

    /** Call right after FXMLLoader.load(). */
    public void init(ServerAdminAuthService authService, Runnable onSuccess) {
        this.authService = authService;
        this.onSuccess = onSuccess;
    }

    @FXML
    private void initialize() {
        passwordField.textProperty().bindBidirectional(passwordTextField.textProperty());
        showPasswordCheckBox.selectedProperty().addListener((obs, was, show) -> {
            passwordField.setVisible(!show);
            passwordField.setManaged(!show);
            passwordTextField.setVisible(show);
            passwordTextField.setManaged(show);
        });
    }

    @FXML
    private void onLoginClicked(ActionEvent event) {
        String email = emailField.getText();
        String password = passwordField.getText();
        if (email == null || email.isBlank() || password == null || password.isEmpty()) {
            showError("Enter your email and password.");
            return;
        }
        hideError();
        loginButton.setDisable(true);

        Thread worker = new Thread(() -> {
            String error = null;
            boolean ok = false;
            try {
                ok = authService.authenticate(email, password);
                if (!ok) {
                    error = ServerAdminAuthService.MSG_INVALID;
                }
            } catch (LockedException e) {
                error = e.getMessage();
            } catch (RuntimeException e) {
                error = "Could not verify credentials. Check the database.";
            }
            boolean success = ok;
            String message = error;
            Platform.runLater(() -> {
                loginButton.setDisable(false);
                if (success) {
                    passwordField.clear();
                    onSuccess.run();
                } else {
                    showError(message);
                }
            });
        }, "server-admin-login");
        worker.setDaemon(true);
        worker.start();
    }

    private void showError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
    }

    private void hideError() {
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);
    }
}