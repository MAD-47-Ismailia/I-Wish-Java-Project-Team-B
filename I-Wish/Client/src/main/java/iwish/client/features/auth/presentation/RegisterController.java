package iwish.client.features.auth.presentation;

import iwish.client.core.navigation.BackgroundTask;
import iwish.client.core.navigation.Navigator;
import iwish.client.core.navigation.Screen;
import iwish.client.core.navigation.ScreenLifecycle;
import iwish.client.core.network.ServiceException;
import iwish.client.core.presentation.AvatarView;
import iwish.client.core.presentation.Motion;
import iwish.client.core.presentation.ResponsiveLayout;
import iwish.client.features.auth.application.AuthService;
import iwish.client.features.auth.application.AuthValidator;
import iwish.client.features.auth.application.AvatarImageProcessor;
import iwish.common.protocol.ErrorCode;
import java.io.File;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Objects;
import javafx.animation.PauseTransition;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Control;
import javafx.scene.control.DateCell;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Window;
import javafx.util.Duration;

public final class RegisterController implements ScreenLifecycle {

    private final Navigator navigator;
    private final AuthService authService;
    private final AuthValidator validator = new AuthValidator();
    private final AvatarImageProcessor avatarProcessor = new AvatarImageProcessor();
    private final RegisterState state = new RegisterState();

    @FXML
    private VBox registerCard;

    @FXML
    private VBox avatarGroup;

    @FXML
    private AvatarView avatarPreview;

    @FXML
    private Button chooseAvatarButton;

    @FXML
    private Hyperlink removeAvatarLink;

    @FXML
    private Label avatarHint;

    @FXML
    private VBox fullNameGroup;

    @FXML
    private GridPane emailBirthGrid;

    @FXML
    private GridPane passwordsGrid;

    @FXML
    private TextField fullNameField;

    @FXML
    private Label fullNameHint;

    @FXML
    private TextField emailField;

    @FXML
    private Label emailHint;

    @FXML
    private DatePicker birthDatePicker;

    @FXML
    private Label birthDateHint;

    @FXML
    private PasswordField passwordField;

    @FXML
    private TextField passwordTextField;

    @FXML
    private Label passwordHint;

    @FXML
    private PasswordField confirmPasswordField;

    @FXML
    private TextField confirmPasswordTextField;

    @FXML
    private Label confirmPasswordHint;

    @FXML
    private CheckBox showPasswordCheckBox;

    @FXML
    private Label statusLabel;

    @FXML
    private VBox connectionErrorBox;

    @FXML
    private Label connectionErrorLabel;

    @FXML
    private Button retryButton;

    @FXML
    private Hyperlink changeServerLink;

    @FXML
    private Button backLink;

    @FXML
    private Button registerButton;

    private String defaultAvatarHint;
    private String defaultFullNameHint;
    private String defaultEmailHint;
    private String defaultBirthDateHint;
    private String defaultPasswordHint;
    private String defaultConfirmPasswordHint;
    private String defaultRegisterButtonText;

    private boolean fullNameErrorShown;
    private boolean emailErrorShown;
    private boolean birthDateErrorShown;
    private boolean passwordErrorShown;
    private boolean confirmPasswordErrorShown;

    private ProgressIndicator spinner;
    private PauseTransition redirectTransition;

    public RegisterController(Navigator navigator, AuthService authService) {
        this.navigator = Objects.requireNonNull(navigator, "navigator");
        this.authService = Objects.requireNonNull(authService, "authService");
    }

    @FXML
    private void initialize() {
        defaultAvatarHint = avatarHint.getText();
        defaultFullNameHint = fullNameHint.getText();
        defaultEmailHint = emailHint.getText();
        defaultBirthDateHint = birthDateHint.getText();
        defaultPasswordHint = passwordHint.getText();
        defaultConfirmPasswordHint = confirmPasswordHint.getText();
        defaultRegisterButtonText = registerButton.getText();

        avatarPreview.setSize(ResponsiveLayout.AVATAR_LARGE);

        spinner = new ProgressIndicator();
        spinner.getStyleClass().add("btn-spinner");

        fullNameField.textProperty().bindBidirectional(state.fullNameProperty());
        emailField.textProperty().bindBidirectional(state.emailProperty());
        birthDatePicker.valueProperty().bindBidirectional(state.birthDateProperty());
        showPasswordCheckBox.selectedProperty().bindBidirectional(state.showPasswordProperty());
        passwordField.textProperty().bindBidirectional(passwordTextField.textProperty());
        confirmPasswordField.textProperty().bindBidirectional(confirmPasswordTextField.textProperty());

        removeAvatarLink.visibleProperty().bind(state.hasAvatarProperty());
        removeAvatarLink.managedProperty().bind(state.hasAvatarProperty());

        configureBirthDatePicker();

        state.showPasswordProperty().addListener((obs, wasSelected, isSelected) -> {
            boolean show = Boolean.TRUE.equals(isSelected);
            Motion.swapPasswordNodes(show, passwordField, passwordTextField);
            Motion.swapPasswordNodes(show, confirmPasswordField, confirmPasswordTextField);
        });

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

        Motion.attachButtonEffects(chooseAvatarButton);
        Motion.attachButtonEffects(registerButton);
        Motion.attachButtonEffects(backLink);
        Motion.attachButtonEffects(retryButton);
        Motion.enterCard(registerCard);
        Motion.staggerIn(List.of(avatarGroup, fullNameGroup, emailBirthGrid, passwordsGrid), 45);
    }

    @Override
    public void onLeave() {
        if (redirectTransition != null) {
            redirectTransition.stop();
            redirectTransition = null;
        }
    }

    @FXML
    private void onChooseAvatarButtonClicked(ActionEvent event) {
        if (state.busyProperty().get()) {
            return;
        }
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Choose Profile Picture");
        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("PNG or JPG Images", "*.png", "*.jpg", "*.jpeg"));
        Window owner = chooseAvatarButton.getScene() != null ? chooseAvatarButton.getScene().getWindow() : null;
        File chosen = chooser.showOpenDialog(owner);
        if (chosen == null) {
            return;
        }

        state.busyProperty().set(true);
        applyHint(avatarHint, defaultAvatarHint, null, chooseAvatarButton);
        BackgroundTask.run("register-avatar-process",
                () -> avatarProcessor.process(chosen),
                bytes -> {
                    state.busyProperty().set(false);
                    state.setAvatarBytes(bytes);
                    state.avatarErrorProperty().set("");
                    avatarPreview.setAvatar(bytes, state.fullNameProperty().get());
                    Motion.zoomIn(avatarPreview);
                    Motion.fadeIn(avatarPreview);
                },
                failure -> {
                    state.busyProperty().set(false);
                    String msg = failure != null && failure.getMessage() != null && !failure.getMessage().isBlank()
                            ? failure.getMessage()
                            : AuthValidator.MSG_AVATAR;
                    state.avatarErrorProperty().set(msg);
                    applyHint(avatarHint, defaultAvatarHint, msg, chooseAvatarButton);
                    Motion.shake(avatarGroup);
                });
    }

    @FXML
    private void onRemoveAvatarLinkClicked(ActionEvent event) {
        state.setAvatarBytes(null);
        state.avatarErrorProperty().set("");
        avatarPreview.setAvatar(null, null);
        applyHint(avatarHint, defaultAvatarHint, null, chooseAvatarButton);
    }

    @FXML
    private void onBackLinkClicked(ActionEvent event) {
        navigator.show(Screen.LOGIN);
    }

    @FXML
    private void onRegisterButtonClicked(ActionEvent event) {
        submitRegister();
    }

    @FXML
    private void onRetryButtonClicked(ActionEvent event) {
        submitRegister();
    }

    @FXML
    private void onChangeServerClicked(ActionEvent event) {
        if (navigator.showServerAddressDialog()) {
            state.connectionFailedProperty().set(false);
        }
    }

    private void submitRegister() {
        if (state.busyProperty().get()) {
            return;
        }
        hideStatus();
        state.connectionFailedProperty().set(false);

        boolean fullNameValid = validateFullNameField();
        boolean emailValid = validateEmailField();
        boolean birthDateValid = validateBirthDateField();
        boolean passwordValid = validatePasswordField();
        boolean confirmValid = validateConfirmPasswordField();

        if (!fullNameValid) {
            fullNameField.requestFocus();
            Motion.shake(fullNameField);
            return;
        }
        if (!emailValid) {
            emailField.requestFocus();
            Motion.shake(emailField);
            return;
        }
        if (!birthDateValid) {
            birthDatePicker.requestFocus();
            Motion.shake(birthDatePicker);
            return;
        }
        if (!passwordValid) {
            getActivePasswordControl().requestFocus();
            Motion.shake(getActivePasswordControl());
            return;
        }
        if (!confirmValid) {
            getActiveConfirmPasswordControl().requestFocus();
            Motion.shake(getActiveConfirmPasswordControl());
            return;
        }

        String trimmedName = state.fullNameProperty().get().trim();
        String normalizedEmail = validator.normalizeEmail(state.emailProperty().get());
        LocalDate birthDate = state.birthDateProperty().get();
        byte[] avatar = state.avatarBytesProperty().get();
        String rawPassword = passwordField.getText();
        state.busyProperty().set(true);

        BackgroundTask.run("client-register",
                () -> authService.register(trimmedName, normalizedEmail, rawPassword, avatar, birthDate),
                user -> {
                    state.busyProperty().set(false);
                    passwordField.clear();
                    confirmPasswordField.clear();
                    showSuccess("Account created! Redirecting to Sign In...");
                    Motion.pulse(registerCard);
                    navigator.playConfetti();

                    redirectTransition = new PauseTransition(Duration.millis(1200));
                    redirectTransition.setOnFinished(done -> navigator.show(Screen.LOGIN));
                    redirectTransition.play();
                },
                failure -> {
                    state.busyProperty().set(false);
                    handleRegisterFailure(failure);
                });
    }

    private void handleRegisterFailure(Throwable failure) {
        if (failure instanceof ServiceException se) {
            if (se.isConnectionError()) {
                connectionErrorLabel.setText(se.getMessage());
                state.connectionFailedProperty().set(true);
                Motion.shake(registerCard);
                return;
            }
            if (se.getErrorCode() == ErrorCode.EMAIL_TAKEN) {
                emailErrorShown = true;
                applyHint(emailHint, defaultEmailHint, se.getMessage(), emailField);
                emailField.requestFocus();
                Motion.shake(emailField);
                return;
            }
        }
        String message = failure != null && failure.getMessage() != null && !failure.getMessage().isBlank()
                ? failure.getMessage()
                : AuthService.MSG_SERVER_ERROR;
        showError(message);
        Motion.shake(registerCard);
    }

    private void configureBirthDatePicker() {
        birthDatePicker.setDayCellFactory(picker -> new DateCell() {
            @Override
            public void updateItem(LocalDate item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    return;
                }
                if (item.isAfter(LocalDate.now())) {
                    setDisable(true);
                }
            }
        });
    }

    private void attachValidationListeners() {
        fullNameField.focusedProperty().addListener((obs, w, focused) -> {
            if (!focused) {
                validateFullNameField();
            }
        });
        fullNameField.textProperty().addListener((obs, o, n) -> {
            if (fullNameErrorShown) {
                validateFullNameField();
            }
        });

        emailField.focusedProperty().addListener((obs, w, focused) -> {
            if (!focused) {
                validateEmailField();
            }
        });
        emailField.textProperty().addListener((obs, o, n) -> {
            if (emailErrorShown) {
                validateEmailField();
            }
        });

        birthDatePicker.focusedProperty().addListener((obs, w, focused) -> {
            if (!focused) {
                validateBirthDateField();
            }
        });
        birthDatePicker.valueProperty().addListener((obs, o, n) -> {
            if (birthDateErrorShown) {
                validateBirthDateField();
            }
        });
        birthDatePicker.getEditor().textProperty().addListener((obs, o, n) -> {
            if (birthDateErrorShown) {
                validateBirthDateField();
            }
        });

        passwordField.focusedProperty().addListener((obs, w, focused) -> {
            if (!focused && !state.showPasswordProperty().get()) {
                validatePasswordField();
            }
        });
        passwordTextField.focusedProperty().addListener((obs, w, focused) -> {
            if (!focused && state.showPasswordProperty().get()) {
                validatePasswordField();
            }
        });
        passwordField.textProperty().addListener((obs, o, n) -> {
            if (passwordErrorShown) {
                validatePasswordField();
            }
            if (confirmPasswordErrorShown) {
                validateConfirmPasswordField();
            }
        });

        confirmPasswordField.focusedProperty().addListener((obs, w, focused) -> {
            if (!focused && !state.showPasswordProperty().get()) {
                validateConfirmPasswordField();
            }
        });
        confirmPasswordTextField.focusedProperty().addListener((obs, w, focused) -> {
            if (!focused && state.showPasswordProperty().get()) {
                validateConfirmPasswordField();
            }
        });
        confirmPasswordField.textProperty().addListener((obs, o, n) -> {
            if (confirmPasswordErrorShown) {
                validateConfirmPasswordField();
            }
        });
    }

    private boolean validateFullNameField() {
        String error = validator.validateFullName(fullNameField.getText());
        fullNameErrorShown = error != null;
        state.fullNameErrorProperty().set(error == null ? "" : error);
        applyHint(fullNameHint, defaultFullNameHint, error, fullNameField);
        return error == null;
    }

    private boolean validateEmailField() {
        String error = validator.validateEmail(emailField.getText());
        emailErrorShown = error != null;
        state.emailErrorProperty().set(error == null ? "" : error);
        applyHint(emailHint, defaultEmailHint, error, emailField);
        return error == null;
    }

    private boolean validateBirthDateField() {
        String raw = birthDatePicker.getEditor().getText();
        LocalDate candidate = birthDatePicker.getValue();
        String error = null;
        if (raw != null && !raw.trim().isEmpty()) {
            try {
                candidate = LocalDate.parse(raw.trim(), DateTimeFormatter.ISO_LOCAL_DATE);
                birthDatePicker.setValue(candidate);
            } catch (DateTimeParseException ex) {
                error = "Use yyyy-mm-dd format.";
            }
        } else {
            candidate = null;
            birthDatePicker.setValue(null);
        }
        if (error == null) {
            error = validator.validateOptionalBirthDate(candidate);
        }
        birthDateErrorShown = error != null;
        state.birthDateErrorProperty().set(error == null ? "" : error);
        applyHint(birthDateHint, defaultBirthDateHint, error, birthDatePicker);
        return error == null;
    }

    private boolean validatePasswordField() {
        String error = validator.validateRegistrationPassword(passwordField.getText());
        passwordErrorShown = error != null;
        state.passwordErrorProperty().set(error == null ? "" : error);
        applyHint(passwordHint, defaultPasswordHint, error, passwordField, passwordTextField);
        return error == null;
    }

    private boolean validateConfirmPasswordField() {
        String error = validator.validateConfirmPassword(passwordField.getText(), confirmPasswordField.getText());
        confirmPasswordErrorShown = error != null;
        state.confirmPasswordErrorProperty().set(error == null ? "" : error);
        applyHint(confirmPasswordHint, defaultConfirmPasswordHint, error, confirmPasswordField, confirmPasswordTextField);
        return error == null;
    }

    private Control getActivePasswordControl() {
        return state.showPasswordProperty().get() ? passwordTextField : passwordField;
    }

    private Control getActiveConfirmPasswordControl() {
        return state.showPasswordProperty().get() ? confirmPasswordTextField : confirmPasswordField;
    }

    private void updateBusyUi(boolean busy) {
        chooseAvatarButton.setDisable(busy);
        registerButton.setDisable(busy);
        backLink.setDisable(busy);
        retryButton.setDisable(busy);
        if (busy) {
            registerButton.setGraphic(spinner);
            registerButton.setText("Creating account...");
        } else {
            registerButton.setGraphic(null);
            registerButton.setText(defaultRegisterButtonText);
        }
    }

    private void showError(String message) {
        state.statusSuccessProperty().set(false);
        state.statusMessageProperty().set(message);
        statusLabel.getStyleClass().removeAll("error-banner", "success-banner");
        statusLabel.getStyleClass().add("error-banner");
        statusLabel.setText(message);
        statusLabel.setVisible(true);
        statusLabel.setManaged(true);
        Motion.fadeIn(statusLabel);
    }

    private void showSuccess(String message) {
        state.statusSuccessProperty().set(true);
        state.statusMessageProperty().set(message);
        statusLabel.getStyleClass().removeAll("error-banner", "success-banner");
        statusLabel.getStyleClass().add("success-banner");
        statusLabel.setText(message);
        statusLabel.setVisible(true);
        statusLabel.setManaged(true);
        Motion.fadeIn(statusLabel);
    }

    private void hideStatus() {
        state.statusMessageProperty().set("");
        statusLabel.setText("");
        statusLabel.setVisible(false);
        statusLabel.setManaged(false);
    }

    private static void applyHint(Label hintLabel, String defaultText, String error, Control... controls) {
        hintLabel.getStyleClass().removeAll("field-hint", "field-hint-error");
        for (Control control : controls) {
            if (control != null) {
                control.getStyleClass().remove("standalone-input-error");
            }
        }
        if (error == null) {
            hintLabel.setText(defaultText);
            hintLabel.getStyleClass().add("field-hint");
        } else {
            hintLabel.setText(error);
            hintLabel.getStyleClass().add("field-hint-error");
            for (Control control : controls) {
                if (control != null) {
                    control.getStyleClass().add("standalone-input-error");
                }
            }
        }
    }
}
