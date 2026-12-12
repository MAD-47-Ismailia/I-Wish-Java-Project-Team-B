package iwish.client.features.auth.presentation;

import iwish.client.core.navigation.BackgroundTask;
import iwish.client.core.navigation.Navigator;
import iwish.client.core.navigation.Screen;
import iwish.client.core.navigation.ScreenLifecycle;
import iwish.client.core.network.ServiceException;
import iwish.client.core.presentation.Motion;
import iwish.client.features.auth.application.AuthService;
import iwish.client.features.auth.application.AuthValidator;
import java.util.Objects;
import javafx.animation.Animation;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Control;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;


public final class LoginController implements ScreenLifecycle {

    private static final double GIFT_ICON_SCALE = 1.20;

    private final Navigator navigator;
    private final AuthService authService;
    private final AuthValidator validator = new AuthValidator();
    private final LoginState state = new LoginState();

    @FXML
    private GridPane authCard;

    @FXML
    private Region giftIcon;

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
    private VBox connectionErrorBox;

    @FXML
    private Label connectionErrorLabel;

    @FXML
    private Button retryButton;

    @FXML
    private Hyperlink changeServerLink;

    @FXML
    private Button loginButton;

    private String defaultEmailHint;
    private String defaultPasswordHint;
    private String defaultLoginButtonText;
    private boolean emailErrorShown;
    private boolean passwordErrorShown;
    private Animation giftAnimation;
    private ProgressIndicator spinner;

    public LoginController(Navigator navigator, AuthService authService) {
        this.navigator = Objects.requireNonNull(navigator, "navigator");
        this.authService = Objects.requireNonNull(authService, "authService");
    }

    @FXML
    private void initialize() {
        defaultEmailHint = emailHint.getText();
        defaultPasswordHint = passwordHint.getText();
        defaultLoginButtonText = loginButton.getText();

        spinner = new ProgressIndicator();
        spinner.getStyleClass().add("btn-spinner");

        emailField.textProperty().bindBidirectional(state.emailProperty());
        showPasswordCheckBox.selectedProperty().bindBidirectional(state.showPasswordProperty());
        passwordField.textProperty().bindBidirectional(passwordTextField.textProperty());

        state.showPasswordProperty().addListener((obs, wasSelected, isSelected) ->
                Motion.swapPasswordNodes(Boolean.TRUE.equals(isSelected), passwordField, passwordTextField));

        state.busyProperty().addListener((obs, wasBusy, isBusy) -> updateBusyUi(Boolean.TRUE.equals(isBusy)));
        state.connectionFailedProperty().addListener((obs, wasFailed, failed) -> {
            boolean show = Boolean.TRUE.equals(failed);
            connectionErrorBox.setVisible(show);
            connectionErrorBox.setManaged(show);
            if (show) {
                Motion.fadeIn(connectionErrorBox);
            }
        });

        attachValidationListeners();

        Motion.attachButtonEffects(loginButton);
        Motion.attachButtonEffects(registerTabButton);
        Motion.attachButtonEffects(retryButton);
        Motion.enterCard(authCard);
        giftAnimation = Motion.startGiftFloat(giftIcon, GIFT_ICON_SCALE);
    }

    @Override
    public void onLeave() {
        if (giftAnimation != null) {
            giftAnimation.stop();
            giftAnimation = null;
        }
    }

    @FXML
    private void onRegisterLinkClicked(ActionEvent event) {
        navigator.show(Screen.REGISTER);
    }

    @FXML
    private void onLoginButtonClicked(ActionEvent event) {
        submitLogin();
    }

    @FXML
    private void onRetryButtonClicked(ActionEvent event) {
        submitLogin();
    }

    @FXML
    private void onChangeServerClicked(ActionEvent event) {
        if (navigator.showServerAddressDialog()) {
            state.connectionFailedProperty().set(false);
        }
    }

    private void submitLogin() {
        if (state.busyProperty().get()) {
            return;
        }
        hideFormError();
        state.connectionFailedProperty().set(false);

        boolean emailValid = validateEmailField();
        boolean passwordValid = validatePasswordField();

        if (!emailValid) {
            emailField.requestFocus();
            Motion.shake(emailField.getParent());
            return;
        }
        if (!passwordValid) {
            getActivePasswordControl().requestFocus();
            Motion.shake(getActivePasswordBox());
            return;
        }

        String normalizedEmail = validator.normalizeEmail(state.emailProperty().get());
        String rawPassword = passwordField.getText();
        state.busyProperty().set(true);

        BackgroundTask.run("client-login",
                () -> authService.login(normalizedEmail, rawPassword),
                user -> {
                    state.busyProperty().set(false);
                    passwordField.clear();
                    navigator.show(Screen.HOME);
                },
                failure -> {
                    state.busyProperty().set(false);
                    handleLoginFailure(failure);
                });
    }

    private void handleLoginFailure(Throwable failure) {
        if (failure instanceof ServiceException se && se.isConnectionError()) {
            connectionErrorLabel.setText(se.getMessage());
            state.connectionFailedProperty().set(true);
            Motion.shake(authCard);
            return;
        }
        String message = failure != null && failure.getMessage() != null && !failure.getMessage().isBlank()
                ? failure.getMessage()
                : AuthService.MSG_INVALID_CREDENTIALS;
        showFormError(message);
        Motion.shake(authCard);
    }

    private void attachValidationListeners() {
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
            if (!isFocused && !state.showPasswordProperty().get()) {
                validatePasswordField();
            }
        });
        passwordTextField.focusedProperty().addListener((obs, wasFocused, isFocused) -> {
            if (!isFocused && state.showPasswordProperty().get()) {
                validatePasswordField();
            }
        });
        passwordField.textProperty().addListener((obs, oldVal, newVal) -> {
            if (passwordErrorShown) {
                validatePasswordField();
            }
        });
    }

    private boolean validateEmailField() {
        String error = validator.validateLoginEmail(emailField.getText());
        emailErrorShown = error != null;
        state.emailErrorProperty().set(error == null ? "" : error);
        applyHint(emailHint, defaultEmailHint, error, emailField.getParent());
        return error == null;
    }

    private boolean validatePasswordField() {
        String error = validator.validateLoginPassword(passwordField.getText());
        passwordErrorShown = error != null;
        state.passwordErrorProperty().set(error == null ? "" : error);
        applyHint(passwordHint, defaultPasswordHint, error, getActivePasswordBox());
        return error == null;
    }

    private Node getActivePasswordBox() {
        return passwordField.getParent() == null ? null : passwordField.getParent().getParent();
    }

    private Control getActivePasswordControl() {
        return state.showPasswordProperty().get() ? passwordTextField : passwordField;
    }

    private void updateBusyUi(boolean busy) {
        loginButton.setDisable(busy);
        registerTabButton.setDisable(busy);
        retryButton.setDisable(busy);
        if (busy) {
            loginButton.setGraphic(spinner);
            loginButton.setText("Signing in...");
        } else {
            loginButton.setGraphic(null);
            loginButton.setText(defaultLoginButtonText);
        }
    }

    private void showFormError(String message) {
        state.formErrorProperty().set(message);
        errorLabel.setText(message);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
        Motion.fadeIn(errorLabel);
    }

    private void hideFormError() {
        state.formErrorProperty().set("");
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
