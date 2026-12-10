package iwish.client.features.auth.presentation;

import iwish.client.core.navigation.Navigator;
import iwish.client.core.navigation.Screen;
import iwish.client.features.auth.application.AuthValidator;
import java.util.Objects;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Control;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

/**
 * Controller for {@code LoginView.fxml}. Validates credentials locally using {@link AuthValidator}.
 */
public final class LoginController {

    private final Navigator navigator;
    private final AuthValidator validator = new AuthValidator();

    @FXML
    private Button registerTabButton;

    @FXML
    private TextField emailField;

    @FXML
    private Label emailHint;

    @FXML
    private CheckBox showPasswordCheckBox;

    @FXML
    private PasswordField passwordField;

    @FXML
    private TextField passwordTextField;

    @FXML
    private Label passwordHint;

    @FXML
    private Label errorLabel;

    @FXML
    private Button loginButton;

    @FXML
    private Label connectionStatusLabel;

    private String defaultEmailHint;
    private String defaultPasswordHint;
    private String defaultStatusText;
    private boolean emailErrorShown;
    private boolean passwordErrorShown;

    public LoginController(Navigator navigator) {
        this.navigator = Objects.requireNonNull(navigator, "navigator");
    }

    @FXML
    private void initialize() {
        defaultEmailHint = emailHint.getText();
        defaultPasswordHint = passwordHint.getText();
        defaultStatusText = connectionStatusLabel.getText();

        passwordField.textProperty().bindBidirectional(passwordTextField.textProperty());
        showPasswordCheckBox.selectedProperty().addListener((obs, wasSelected, isSelected) -> {
            passwordTextField.setVisible(isSelected);
            passwordTextField.setManaged(isSelected);
            passwordField.setVisible(!isSelected);
            passwordField.setManaged(!isSelected);
        });

        emailField.focusedProperty().addListener((obs, wasFocused, isFocused) -> {
            if (!isFocused) {
                validateEmailField();
            }
        });
        emailField.textProperty().addListener((obs, oldVal, newVal) -> {
            if (emailErrorShown) {
                validateEmailField();
            }
        });

        passwordField.focusedProperty().addListener((obs, wasFocused, isFocused) -> {
            if (!isFocused && !showPasswordCheckBox.isSelected()) {
                validatePasswordField();
            }
        });
        passwordTextField.focusedProperty().addListener((obs, wasFocused, isFocused) -> {
            if (!isFocused && showPasswordCheckBox.isSelected()) {
                validatePasswordField();
            }
        });
        passwordField.textProperty().addListener((obs, oldVal, newVal) -> {
            if (passwordErrorShown) {
                validatePasswordField();
            }
        });
    }

    @FXML
    private void onRegisterLinkClicked(ActionEvent event) {
        navigator.show(Screen.REGISTER);
    }

    @FXML
    private void onLoginButtonClicked(ActionEvent event) {
        hideFormError();
        boolean emailValid = validateEmailField();
        boolean passwordValid = validatePasswordField();

        if (!emailValid) {
            emailField.requestFocus();
            connectionStatusLabel.setText(defaultStatusText);
            return;
        }
        if (!passwordValid) {
            getActivePasswordControl().requestFocus();
            connectionStatusLabel.setText(defaultStatusText);
            return;
        }

        // TODO: call AuthService here
        connectionStatusLabel.setText("Validation passed (server not connected yet)");
    }

    private boolean validateEmailField() {
        String error = validator.validateLoginEmail(emailField.getText());
        emailErrorShown = error != null;
        applyHint(emailHint, defaultEmailHint, error, emailField.getParent());
        return error == null;
    }

    private boolean validatePasswordField() {
        String error = validator.validateLoginPassword(passwordField.getText());
        passwordErrorShown = error != null;
        Node inputBox = passwordField.getParent() == null ? null : passwordField.getParent().getParent();
        applyHint(passwordHint, defaultPasswordHint, error, inputBox);
        return error == null;
    }

    private Control getActivePasswordControl() {
        return showPasswordCheckBox.isSelected() ? passwordTextField : passwordField;
    }

    private void hideFormError() {
        errorLabel.setText("");
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);
    }

    private static void applyHint(Label hintLabel, String defaultText, String error, Node boxNode) {
        hintLabel.getStyleClass().removeAll("field-hint", "field-hint-error");
        if (boxNode != null) {
            boxNode.getStyleClass().remove("text-input-box-error");
        }
        if (error == null) {
            hintLabel.setText(defaultText);
            hintLabel.getStyleClass().add("field-hint");
        } else {
            hintLabel.setText(error);
            hintLabel.getStyleClass().add("field-hint-error");
            if (boxNode != null) {
                boxNode.getStyleClass().add("text-input-box-error");
            }
        }
    }
}
