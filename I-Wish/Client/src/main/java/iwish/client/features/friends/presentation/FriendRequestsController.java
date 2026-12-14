package iwish.client.features.friends.presentation;

import iwish.client.core.navigation.BackgroundTask;
import iwish.client.core.navigation.Navigator;
import iwish.client.core.navigation.Screen;
import iwish.client.core.presentation.AvatarView;
import iwish.client.core.presentation.ResponsiveLayout;
import iwish.client.features.friends.application.FriendRequest;
import iwish.client.features.friends.application.FriendsService;
import java.util.Objects;
import java.util.function.Consumer;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

public final class FriendRequestsController {

    private final Navigator navigator;
    private final FriendsService friendsService;
    private final FriendRequestsState state = new FriendRequestsState();

    @FXML
    private ListView<FriendRequest> requestsListView;

    @FXML
    private Label emptyLabel;

    @FXML
    private Label errorLabel;

    @FXML
    private Label infoLabel;

    @FXML
    private Button acceptButton;

    @FXML
    private Button declineButton;

    public FriendRequestsController(Navigator navigator, FriendsService friendsService) {
        this.navigator = Objects.requireNonNull(navigator, "navigator");
        this.friendsService = Objects.requireNonNull(friendsService, "friendsService");
    }

    @FXML
    private void initialize() {
        requestsListView.setItems(state.getRequests());
        requestsListView.setCellFactory(list -> new RequestCell());
        requestsListView.setPlaceholder(emptyLabel);
        errorLabel.textProperty().bind(state.errorProperty());
        infoLabel.textProperty().bind(state.infoProperty());
        var noSelection = requestsListView.getSelectionModel().selectedItemProperty().isNull().or(state.busyProperty());
        acceptButton.disableProperty().bind(noSelection);
        declineButton.disableProperty().bind(noSelection);
        BackgroundTask.run("friends-requests-load", friendsService::listFriendRequests, state::setRequests,
                error -> state.errorProperty().set("Could not load friend requests."));
    }

    @FXML
    private void onAcceptButtonClicked(ActionEvent event) {
        answer(friendsService::acceptFriendRequest, "You are now friends with ");
    }

    @FXML
    private void onDeclineButtonClicked(ActionEvent event) {
        answer(friendsService::declineFriendRequest, "Declined the request from ");
    }

    private void answer(Consumer<FriendRequest> action, String doneText) {
        FriendRequest request = requestsListView.getSelectionModel().getSelectedItem();
        if (request == null) {
            return;
        }
        state.busyProperty().set(true);
        state.errorProperty().set("");
        BackgroundTask.run("friends-answer-request",
                () -> {
                    action.accept(request);
                    return friendsService.listFriendRequests();
                },
                requests -> {
                    state.busyProperty().set(false);
                    state.setRequests(requests);
                    state.infoProperty().set(doneText + request.displayName() + ".");
                },
                failure -> {
                    state.busyProperty().set(false);
                    state.errorProperty().set(failure.getMessage());
                });
    }

    @FXML
    private void onBackButtonClicked(ActionEvent event) {
        if (!navigator.back()) {
            navigator.show(Screen.HOME);
        }
    }

    private static final class RequestCell extends ListCell<FriendRequest> {

        @Override
        protected void updateItem(FriendRequest request, boolean empty) {
            super.updateItem(request, empty);
            if (empty || request == null) {
                setText(null);
                setGraphic(null);
                return;
            }
            AvatarView avatar = new AvatarView(ResponsiveLayout.AVATAR_MEDIUM);
            avatar.setAvatar(request.avatar(), request.displayName());
            Label name = new Label(request.displayName());
            name.getStyleClass().add("contact-name");
            Label email = new Label(request.email());
            email.getStyleClass().add("contact-presence");
            HBox row = new HBox(avatar, new VBox(2, name, email));
            row.setAlignment(Pos.CENTER_LEFT);
            row.getStyleClass().add("contact-row");
            setText(null);
            setGraphic(row);
        }
    }
}
