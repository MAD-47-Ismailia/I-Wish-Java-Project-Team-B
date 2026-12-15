package iwish.client.features.friends.presentation;

import iwish.client.core.navigation.BackgroundTask;
import iwish.client.core.navigation.Navigator;
import iwish.client.core.navigation.Screen;
import iwish.client.features.auth.application.AuthValidator;
import iwish.client.features.friends.application.FriendsService;
import java.util.Objects;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;

public final class AddFriendController {

    private final Navigator navigator;
    private final FriendsService friendsService;
    private final AuthValidator validator = new AuthValidator();
    private final AddFriendState state = new AddFriendState();

    @FXML
    private TextField emailField;

    @FXML
    private Label errorLabel;

    @FXML
    private Label infoLabel;

    @FXML
    private Button sendButton;

    public AddFriendController(Navigator navigator, FriendsService friendsService) {
        this.navigator = Objects.requireNonNull(navigator, "navigator");
        this.friendsService = Objects.requireNonNull(friendsService, "friendsService");
    }

    @FXML
    private void initialize() {
        emailField.textProperty().bindBidirectional(state.emailProperty());
        errorLabel.textProperty().bind(state.errorProperty());
        infoLabel.textProperty().bind(state.infoProperty());
        sendButton.disableProperty().bind(state.busyProperty());
    }

    @FXML
    private void onSendButtonClicked(ActionEvent event) {
        String email = state.emailProperty().get() == null ? "" : state.emailProperty().get().strip();
        String error = validator.validateLoginEmail(email);
        if (error != null) {
            state.showError(error);
            emailField.requestFocus();
            return;
        }
        state.busyProperty().set(true);
        BackgroundTask.run("friends-send-request",
                () -> {
                    return friendsService.sendFriendRequest(email);
                },
                nowFriends -> {
                    state.busyProperty().set(false);
                    if (nowFriends) {
                        state.showNowFriends(email);
                    } else {
                        state.showSent(email);
                    }
                },
                failure -> {
                    state.busyProperty().set(false);
                    state.showError(failure.getMessage());
                });
    }

    @FXML
    private void onBackButtonClicked(ActionEvent event) {
        if (!navigator.back()) {
            navigator.show(Screen.HOME);
        }
    }
}
