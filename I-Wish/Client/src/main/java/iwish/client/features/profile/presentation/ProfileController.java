package iwish.client.features.profile.presentation;

import iwish.client.core.SessionHolder;
import iwish.client.core.navigation.BackgroundTask;
import iwish.client.core.navigation.Navigator;
import iwish.client.core.navigation.Screen;
import iwish.client.core.navigation.ScreenLifecycle;
import iwish.client.core.presentation.AvatarView;
import iwish.client.core.presentation.Motion;
import iwish.client.core.presentation.ResponsiveLayout;
import iwish.client.features.auth.application.AuthService;
import iwish.client.features.auth.application.AuthValidator;
import iwish.client.features.auth.application.AvatarImageProcessor;
import iwish.common.auth.User;
import java.io.File;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Objects;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.DateCell;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Window;

public final class ProfileController implements ScreenLifecycle {

    private final Navigator navigator;
    private final AuthService authService;
    private final SessionHolder sessionHolder;
    private final AuthValidator validator = new AuthValidator();
    private final AvatarImageProcessor avatarProcessor = new AvatarImageProcessor();
    private final ProfileState state = new ProfileState();

    @FXML
    private VBox profileCard;

    @FXML
    private StackPane avatarContainer;

    @FXML
    private AvatarView avatarView;

    @FXML
    private ProgressIndicator avatarSpinner;

    @FXML
    private Label fullNameLabel;

    @FXML
    private Label emailLabel;

    @FXML
    private Label friendsCountLabel;

    @FXML
    private Button changePhotoButton;

    @FXML
    private Button removePhotoButton;

    @FXML
    private VBox birthDateEditorBox;

    @FXML
    private DatePicker birthDatePicker;

    @FXML
    private Label birthDateHintLabel;

    @FXML
    private HBox birthDateReadOnlyBox;

    @FXML
    private Label birthDateValueLabel;

    @FXML
    private Label errorLabel;

    @FXML
    private Label statusLabel;

    @FXML
    private Button saveButton;

    @FXML
    private Button backButton;

    @FXML
    private Button logoutButton;

    private byte[] stagedAvatarBytes;
    private boolean avatarStaged;
    private boolean stagedRemoveAvatar;
    private Runnable sessionUnsub;

    public ProfileController(Navigator navigator, AuthService authService, SessionHolder sessionHolder) {
        this.navigator = Objects.requireNonNull(navigator, "navigator");
        this.authService = Objects.requireNonNull(authService, "authService");
        this.sessionHolder = Objects.requireNonNull(sessionHolder, "sessionHolder");
    }

    @FXML
    private void initialize() {
        avatarView.setSize(ResponsiveLayout.AVATAR_PROFILE);
        fullNameLabel.textProperty().bind(state.fullNameProperty());
        emailLabel.textProperty().bind(state.emailProperty());
        friendsCountLabel.textProperty().bind(state.friendsCountTextProperty());
        birthDateValueLabel.textProperty().bind(state.formattedBirthDateProperty());

        birthDateEditorBox.visibleProperty().bind(state.birthDateEditableProperty());
        birthDateEditorBox.managedProperty().bind(state.birthDateEditableProperty());
        birthDateReadOnlyBox.visibleProperty().bind(state.birthDateEditableProperty().not());
        birthDateReadOnlyBox.managedProperty().bind(state.birthDateEditableProperty().not());

        removePhotoButton.visibleProperty().bind(state.hasAvatarProperty());
        removePhotoButton.managedProperty().bind(state.hasAvatarProperty());

        changePhotoButton.disableProperty().bind(state.busyProperty());
        removePhotoButton.disableProperty().bind(state.busyProperty());
        saveButton.disableProperty().bind(state.busyProperty());
        birthDatePicker.disableProperty().bind(state.busyProperty());
        logoutButton.disableProperty().bind(state.busyProperty());

        configureBirthDatePicker();
        bindFeedbackLabels();

        sessionUnsub = sessionHolder.addListener(user -> Platform.runLater(() -> applyUserToView(user)));
        sessionHolder.getCurrentUser().ifPresent(this::applyUserToView);

        Motion.attachButtonEffects(changePhotoButton);
        Motion.attachButtonEffects(removePhotoButton);
        Motion.attachButtonEffects(saveButton);
        Motion.attachButtonEffects(backButton);
        Motion.attachButtonEffects(logoutButton);
        Motion.enterCard(profileCard);
        Motion.zoomIn(avatarContainer);
        Motion.staggerIn(List.of(avatarContainer, birthDateEditorBox, saveButton), 45);

        refreshProfileFromServer();
        loadFriendsCount();
    }

    @Override
    public void onLeave() {
        if (sessionUnsub != null) {
            sessionUnsub.run();
            sessionUnsub = null;
        }
    }

    @FXML
    private void onChangePhotoButtonClicked(ActionEvent event) {
        if (state.busyProperty().get()) {
            return;
        }
        clearFeedback();

        FileChooser chooser = new FileChooser();
        chooser.setTitle("Choose Profile Picture");
        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("PNG or JPG Images", "*.png", "*.jpg", "*.jpeg"));

        Window owner = changePhotoButton.getScene() != null ? changePhotoButton.getScene().getWindow() : null;
        File chosen = chooser.showOpenDialog(owner);
        if (chosen == null) {
            return;
        }

        state.busyProperty().set(true);
        setAvatarSpinnerVisible(true);

        BackgroundTask.run("profile-avatar-process",
                () -> avatarProcessor.process(chosen),
                processedBytes -> {
                    setAvatarSpinnerVisible(false);
                    state.busyProperty().set(false);
                    stagedAvatarBytes = processedBytes;
                    avatarStaged = true;
                    stagedRemoveAvatar = false;
                    avatarView.setAvatar(processedBytes, state.fullNameProperty().get());
                    state.hasAvatarProperty().set(true);
                    Motion.zoomIn(avatarView);
                    state.statusMessageProperty().set("Photo ready. Click Save changes to apply.");
                },
                failure -> {
                    setAvatarSpinnerVisible(false);
                    state.busyProperty().set(false);
                    String msg = failure != null && failure.getMessage() != null && !failure.getMessage().isBlank()
                            ? failure.getMessage()
                            : "Could not process the selected image.";
                    state.errorMessageProperty().set(msg);
                    Motion.shake(avatarContainer);
                });
    }

    @FXML
    private void onRemovePhotoButtonClicked(ActionEvent event) {
        if (state.busyProperty().get()) {
            return;
        }
        clearFeedback();
        stagedAvatarBytes = null;
        avatarStaged = true;
        stagedRemoveAvatar = true;
        avatarView.setAvatar(null, state.fullNameProperty().get());
        state.hasAvatarProperty().set(false);
        state.statusMessageProperty().set("Photo removed. Click Save changes to apply.");
    }

    @FXML
    private void onSaveButtonClicked(ActionEvent event) {
        if (state.busyProperty().get()) {
            return;
        }
        clearFeedback();

        LocalDate birthDateToSave = null;
        if (state.birthDateEditableProperty().get()) {
            birthDateToSave = readAndValidateBirthDate();
            if (state.birthDateErrorProperty().get() != null && !state.birthDateErrorProperty().get().isEmpty()) {
                Motion.shake(birthDatePicker);
                return;
            }
        }

        byte[] avatarToSend = avatarStaged && !stagedRemoveAvatar ? stagedAvatarBytes : null;
        boolean removeAvatarToSend = avatarStaged && stagedRemoveAvatar;

        if (avatarToSend == null && !removeAvatarToSend && birthDateToSave == null) {
            state.statusMessageProperty().set("Your profile is already up to date.");
            return;
        }

        state.busyProperty().set(true);
        setAvatarSpinnerVisible(avatarToSend != null || removeAvatarToSend);
        LocalDate finalBirthDate = birthDateToSave;

        BackgroundTask.run("profile-save",
                () -> navigator.updateProfile(avatarToSend, removeAvatarToSend, finalBirthDate),
                updatedUser -> {
                    setAvatarSpinnerVisible(false);
                    state.busyProperty().set(false);
                    stagedAvatarBytes = null;
                    avatarStaged = false;
                    stagedRemoveAvatar = false;
                    applyUserToView(updatedUser);
                    Motion.fadeIn(avatarView);
                    Motion.pulse(profileCard);
                    state.statusMessageProperty().set("Profile saved.");
                },
                failure -> {
                    setAvatarSpinnerVisible(false);
                    state.busyProperty().set(false);
                    sessionHolder.getCurrentUser().ifPresent(this::applyUserToView);
                    String msg = failure != null && failure.getMessage() != null && !failure.getMessage().isBlank()
                            ? failure.getMessage()
                            : AuthService.MSG_SERVER_ERROR;
                    state.errorMessageProperty().set(msg);
                    Motion.shake(profileCard);
                    if (msg.toLowerCase().contains("birth date")) {
                        refreshProfileFromServer();
                    }
                });
    }

    @FXML
    private void onBackButtonClicked(ActionEvent event) {
        if (!navigator.back()) {
            navigator.show(Screen.HOME);
        }
    }

    @FXML
    private void onLogoutButtonClicked(ActionEvent event) {
        navigator.performLogout();
    }

    private void refreshProfileFromServer() {
        BackgroundTask.run("profile-refresh",
                authService::getProfile,
                user -> {
                    if (!avatarStaged) {
                        applyUserToView(user);
                    }
                },
                failure -> sessionHolder.getCurrentUser().ifPresent(this::applyUserToView));
    }

    private void loadFriendsCount() {
        state.friendsLoadingProperty().set(true);
        BackgroundTask.run("profile-friends-count",
                () -> null,
                count -> state.setFriendsCount((Integer) count),
                failure -> state.setFriendsFailure());
    }

    private void applyUserToView(User user) {
        if (user == null) {
            return;
        }
        state.applyUser(user);
        stagedAvatarBytes = null;
        avatarStaged = false;
        stagedRemoveAvatar = false;
        avatarView.setAvatar(user.getAvatar(), user.getFullName());
        if (user.getBirthDate() != null) {
            birthDatePicker.setValue(user.getBirthDate());
        }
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

    private LocalDate readAndValidateBirthDate() {
        String rawText = birthDatePicker.getEditor().getText();
        LocalDate candidate = birthDatePicker.getValue();
        if (rawText != null && !rawText.trim().isEmpty()) {
            try {
                candidate = LocalDate.parse(rawText.trim(), DateTimeFormatter.ISO_LOCAL_DATE);
                birthDatePicker.setValue(candidate);
            } catch (DateTimeParseException ex) {
                state.birthDateErrorProperty().set("Use yyyy-mm-dd format for birth date.");
                return null;
            }
        } else {
            candidate = null;
            birthDatePicker.setValue(null);
        }

        String validationError = validator.validateOptionalBirthDate(candidate);
        if (validationError != null) {
            state.birthDateErrorProperty().set(validationError);
            return null;
        }
        return candidate;
    }

    private void bindFeedbackLabels() {
        state.errorMessageProperty().addListener((obs, oldVal, newVal) -> {
            boolean show = newVal != null && !newVal.isBlank();
            errorLabel.setText(show ? newVal : "");
            errorLabel.setVisible(show);
            errorLabel.setManaged(show);
            if (show) {
                Motion.fadeIn(errorLabel);
            }
        });

        state.statusMessageProperty().addListener((obs, oldVal, newVal) -> {
            boolean show = newVal != null && !newVal.isBlank();
            statusLabel.setText(show ? newVal : "");
            statusLabel.setVisible(show);
            statusLabel.setManaged(show);
            if (show) {
                Motion.fadeIn(statusLabel);
            }
        });

        state.birthDateErrorProperty().addListener((obs, oldVal, newVal) -> {
            boolean hasError = newVal != null && !newVal.isBlank();
            birthDateHintLabel.getStyleClass().removeAll("field-hint", "field-hint-error");
            birthDateHintLabel.getStyleClass().add(hasError ? "field-hint-error" : "field-hint");
            birthDateHintLabel.setText(hasError
                    ? newVal
                    : "Add your birthday so friends can celebrate. You can set it only once.");
        });
    }

    private void clearFeedback() {
        state.errorMessageProperty().set("");
        state.statusMessageProperty().set("");
        state.birthDateErrorProperty().set("");
    }

    private void setAvatarSpinnerVisible(boolean visible) {
        if (avatarSpinner != null) {
            avatarSpinner.setVisible(visible);
            avatarSpinner.setManaged(visible);
        }
    }
}
