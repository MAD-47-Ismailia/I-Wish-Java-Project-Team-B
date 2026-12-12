package iwish.client.features.friends.presentation;

import iwish.client.core.navigation.BackgroundTask;
import iwish.client.core.navigation.Navigator;
import iwish.client.core.navigation.Screen;
import iwish.client.core.presentation.Motion;
import iwish.client.features.friends.application.Friend;
import iwish.client.features.friends.application.FriendsService;
import java.util.List;
import java.util.Objects;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;

public final class HomeController {

    private final Navigator navigator;
    private final FriendsService friendsService;
    private final HomeState state = new HomeState();

    @FXML
    private Label friendCountLabel;

    @FXML
    private Label pendingRequestsLabel;

    @FXML
    private ListView<Friend> onlineFriendsListView;

    @FXML
    private Label emptyLabel;

    @FXML
    private Label errorLabel;

    public HomeController(Navigator navigator, FriendsService friendsService) {
        this.navigator = Objects.requireNonNull(navigator, "navigator");
        this.friendsService = Objects.requireNonNull(friendsService, "friendsService");
    }

    @FXML
    private void initialize() {
        onlineFriendsListView.setItems(state.getOnlineFriends());
        onlineFriendsListView.setCellFactory(list -> new FriendListCell());
        onlineFriendsListView.setPlaceholder(emptyLabel);
        friendCountLabel.textProperty().bind(state.friendCountProperty().asString());
        pendingRequestsLabel.textProperty().bind(
                state.pendingRequestCountProperty().map(count -> state.pendingRequestsText()));
        errorLabel.textProperty().bind(state.errorProperty());
        Motion.enterCard(onlineFriendsListView.getParent());
        refresh();
    }

    private void refresh() {
        BackgroundTask.run("home-refresh",
                () -> new Snapshot(friendsService.listFriends(), friendsService.pendingRequestCount()),
                snapshot -> state.apply(snapshot.friends(), snapshot.pendingRequests()),
                error -> state.errorProperty().set("Could not load your friends."));
    }

    private record Snapshot(List<Friend> friends, int pendingRequests) {
    }

    @FXML
    private void onFriendsButtonClicked(ActionEvent event) {
        navigator.show(Screen.FRIENDS);
    }

    @FXML
    private void onAddFriendButtonClicked(ActionEvent event) {
        navigator.show(Screen.ADD_FRIEND);
    }

    @FXML
    private void onRequestsButtonClicked(ActionEvent event) {
        navigator.show(Screen.FRIEND_REQUESTS);
    }

    @FXML
    private void onChatsButtonClicked(ActionEvent event) {
        navigator.show(Screen.CHAT_LIST);
    }

    @FXML
    private void onNotificationsButtonClicked(ActionEvent event) {
        navigator.show(Screen.NOTIFICATIONS);
    }

    @FXML
    private void onContributeButtonClicked(ActionEvent event) {
        navigator.show(Screen.CONTRIBUTE);
    }
}
