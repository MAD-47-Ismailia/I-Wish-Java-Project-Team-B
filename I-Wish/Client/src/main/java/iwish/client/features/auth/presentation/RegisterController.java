package iwish.client.features.auth.presentation;

import iwish.client.core.navigation.Navigator;
import iwish.client.core.navigation.Screen;
import iwish.client.features.auth.application.AuthValidator;
import iwish.client.features.auth.application.AvatarProcessor;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Objects;
import javafx.concurrent.Task;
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
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Region;
import javafx.scene.shape.Circle;
import javafx.stage.FileChooser;
import javafx.stage.Window;
import javafx.util.StringConverter;

/**
 * Controller for {@code RegisterView.fxml}. Validates registration fields via {@link AuthValidator}
 * and processes optional avatars off the JavaFX thread via {@link AvatarProcessor}.
 */
public final class RegisterController {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final Navigator navigator;
    private final AuthValidator validator = new AuthValidator();
    private final AvatarProcessor avatarProcessor = new AvatarProcessor(validator);

    @FXML
    private Region avatarPlaceholderIcon;

    @FXML
    private ImageView avatarPreview;

    @FXML
    private Button chooseAvatarButton;

    @FXML
    private Hyperlink removeAvatarLink;

    @FXML
    private Label avatarHint;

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
    private Label errorLabel;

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

    private boolean fullNameErrorShown;
    private boolean emailErrorShown;
    private boolean birthDateErrorShown;
    private boolean passwordErrorShown;
    private boolean confirmPasswordErrorShown;

    private byte[] processedAvatarBytes;

    public RegisterController(Navigator navigator) {
        this.navigator = Objects.requireNonNull(navigator, "navigator");
    }

    @FXML
    private void initialize() {
        defaultAvatarHint = avatarHint.getText();
        defaultFullNameHint = fullNameHint.getText();
        defaultEmailHint = emailHint.getText();
        defaultBirthDateHint = birthDateHint.getText();
        defaultPasswordHint = passwordHint.getText();
        defaultConfirmPasswordHint = confirmPasswordHint.getText();

        avatarPreview.setClip(new Circle(32.0, 32.0, 32.0));
        configureBirthDatePicker();
        bindPasswordVisibility();
        attachValidationListeners();
    }

    @FXML
    private void onChooseAvatarButtonClicked(ActionEvent event) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Choose Profile Photo");
        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Images (PNG, JPG)", "*.png", "*.jpg", "*.jpeg"));
        Window owner = chooseAvatarButton.getScene() == null ? null : chooseAvatarButton.getScene().getWindow();
        File selected = chooser.showOpenDialog(owner);
        if (selected == null) {
            return;
        }

        chooseAvatarButton.setDisable(true);
        applyHint(avatarHint, defaultAvatarHint, null);

        // Run file I/O, cropping, and JPEG encoding off the JavaFX Application Thread.
        Task<AvatarProcessor.Result> task = new Task<>() {
            @Override
            protected AvatarProcessor.Result call() {
                return avatarProcessor.process(selected);
            }
        };
        task.setOnSucceeded(e -> {
            chooseAvatarButton.setDisable(false);
            AvatarProcessor.Result result = task.getValue();
            if (result.isSuccess()) {
                processedAvatarBytes = result.getBytes();
                avatarPreview.setImage(new Image(new ByteArrayInputStream(processedAvatarBytes)));
                avatarPlaceholderIcon.setVisible(false);
                avatarPlaceholderIcon.setManaged(false);
                removeAvatarLink.setVisible(true);
                removeAvatarLink.setManaged(true);
                applyHint(avatarHint, defaultAvatarHint, null);
            } else {
                applyHint(avatarHint, defaultAvatarHint, result.getError());
            }
        });
        task.setOnFailed(e -> {
            chooseAvatarButton.setDisable(false);
            applyHint(avatarHint, defaultAvatarHint, AuthValidator.MSG_AVATAR);
        });

        Thread worker = new Thread(task, "iwish-avatar-processor");
        worker.setDaemon(true);
        worker.start();
    }

    @FXML
    private void onRemoveAvatarLinkClicked(ActionEvent event) {
        processedAvatarBytes = null;
        avatarPreview.setImage(null);
        avatarPlaceholderIcon.setVisible(true);
        avatarPlaceholderIcon.setManaged(true);
        removeAvatarLink.setVisible(false);
        removeAvatarLink.setManaged(false);
        applyHint(avatarHint, defaultAvatarHint, null);
    }

    @FXML
    private void onBackLinkClicked(ActionEvent event) {
        navigator.show(Screen.LOGIN);
    }

    @FXML
    private void onRegisterButtonClicked(ActionEvent event) {
        hideFormError();
        commitBirthDateEditor();

        boolean fullNameValid = validateFullNameField();
        boolean emailValid = validateEmailField();
        boolean birthDateValid = validateBirthDateField();
        boolean passwordValid = validatePasswordField();
        boolean confirmValid = validateConfirmPasswordField();

        if (!fullNameValid) {
            fullNameField.requestFocus();
            return;
        }
        if (!emailValid) {
            emailField.requestFocus();
            return;
        }
        if (!birthDateValid) {
            birthDatePicker.requestFocus();
            return;
        }
        if (!passwordValid) {
            getActivePasswordControl().requestFocus();
            return;
        }
        if (!confirmValid) {
            getActiveConfirmPasswordControl().requestFocus();
            return;
        }

        // TODO: call AuthService here
        errorLabel.setText("Validation passed (server not connected yet)");
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
    }

    private void configureBirthDatePicker() {
        birthDatePicker.setEditable(true);
        birthDatePicker.setDayCellFactory(picker -> new DateCell() {
            @Override
            public void updateItem(LocalDate item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null || item.isAfter(LocalDate.now())) {
                    setDisable(true);
                }
            }
        });
        birthDatePicker.setConverter(new StringConverter<>() {
            @Override
            public String toString(LocalDate date) {
                return date == null ? "" : DATE_FMT.format(date);
            }

            @Override
            public LocalDate fromString(String text) {
                if (text == null || text.trim().isEmpty()) {
                    return null;
                }
                try {
                    return LocalDate.parse(text.trim(), DATE_FMT);
                } catch (DateTimeParseException ex) {
                    return null;
                }
            }
        });
    }

    private void commitBirthDateEditor() {
        String text = birthDatePicker.getEditor().getText();
        if (text == null || text.trim().isEmpty()) {
            birthDatePicker.setValue(null);
            return;
        }
        try {
            birthDatePicker.setValue(LocalDate.parse(text.trim(), DATE_FMT));
        } catch (DateTimeParseException ex) {
            birthDatePicker.setValue(null);
        }
    }

    private void bindPasswordVisibility() {
        passwordField.textProperty().bindBidirectional(passwordTextField.textProperty());
        confirmPasswordField.textProperty().bindBidirectional(confirmPasswordTextField.textProperty());
        showPasswordCheckBox.selectedProperty().addListener((obs, wasSelected, isSelected) -> {
            passwordTextField.setVisible(isSelected);
            passwordTextField.setManaged(isSelected);
            passwordField.setVisible(!isSelected);
            passwordField.setManaged(!isSelected);

            confirmPasswordTextField.setVisible(isSelected);
            confirmPasswordTextField.setManaged(isSelected);
            confirmPasswordField.setVisible(!isSelected);
            confirmPasswordField.setManaged(!isSelected);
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
                commitBirthDateEditor();
                validateBirthDateField();
            }
        });
        birthDatePicker.valueProperty().addListener((obs, o, n) -> {
            if (birthDateErrorShown) {
                validateBirthDateField();
            }
        });

        passwordField.focusedProperty().addListener((obs, w, focused) -> {
            if (!focused && !showPasswordCheckBox.isSelected()) {
                validatePasswordField();
            }
        });
        passwordTextField.focusedProperty().addListener((obs, w, focused) -> {
            if (!focused && showPasswordCheckBox.isSelected()) {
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
            if (!focused && !showPasswordCheckBox.isSelected()) {
                validateConfirmPasswordField();
            }
        });
        confirmPasswordTextField.focusedProperty().addListener((obs, w, focused) -> {
            if (!focused && showPasswordCheckBox.isSelected()) {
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
        applyHint(fullNameHint, defaultFullNameHint, error, fullNameField);
        return error == null;
    }

    private boolean validateEmailField() {
        String error = validator.validateEmail(emailField.getText());
        emailErrorShown = error != null;
        applyHint(emailHint, defaultEmailHint, error, emailField);
        return error == null;
    }

    private boolean validateBirthDateField() {
        String error = validator.validateBirthDate(birthDatePicker.getValue());
        birthDateErrorShown = error != null;
        applyHint(birthDateHint, defaultBirthDateHint, error, birthDatePicker);
        return error == null;
    }

    private boolean validatePasswordField() {
        String error = validator.validateRegistrationPassword(passwordField.getText());
        passwordErrorShown = error != null;
        applyHint(passwordHint, defaultPasswordHint, error, passwordField, passwordTextField);
        return error == null;
    }

    private boolean validateConfirmPasswordField() {
        String error = validator.validateConfirmPassword(passwordField.getText(), confirmPasswordField.getText());
        confirmPasswordErrorShown = error != null;
        applyHint(confirmPasswordHint, defaultConfirmPasswordHint, error, confirmPasswordField, confirmPasswordTextField);
        return error == null;
    }

    private Control getActivePasswordControl() {
        return showPasswordCheckBox.isSelected() ? passwordTextField : passwordField;
    }

    private Control getActiveConfirmPasswordControl() {
        return showPasswordCheckBox.isSelected() ? confirmPasswordTextField : confirmPasswordField;
    }

    private void hideFormError() {
        errorLabel.setText("");
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);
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
