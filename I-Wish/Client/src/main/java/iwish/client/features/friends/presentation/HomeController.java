package iwish.client.features.friends.presentation;

import iwish.client.core.navigation.BackgroundTask;
import iwish.client.core.navigation.ChatRoomArgs;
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
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseButton;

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
        onlineFriendsListView.setOnMouseClicked(event -> {
            if (event.getButton() == MouseButton.PRIMARY && event.getClickCount() == 2) {
                openSelectedFriendChat();
            }
        });
        onlineFriendsListView.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ENTER) {
                openSelectedFriendChat();
            }
        });

        friendCountLabel.textProperty().bind(state.friendCountProperty().asString());
        pendingRequestsLabel.textProperty().bind(
                state.pendingRequestCountProperty().map(count -> state.pendingRequestsText()));
        errorLabel.textProperty().bind(state.errorProperty());
        Motion.enterCard(onlineFriendsListView.getParent());
        refresh();
    }

    private void openSelectedFriendChat() {
        Friend friend = onlineFriendsListView.getSelectionModel().getSelectedItem();
        if (friend == null) {
            return;
        }
        navigator.navigateTo(Screen.CHAT_ROOM, ChatRoomArgs.direct(
                friend.userId(), friend.displayName(), friend.avatar()));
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
        navigator.navigateTo(Screen.FRIENDS, null);
    }

    @FXML
    private void onAddFriendButtonClicked(ActionEvent event) {
        navigator.navigateTo(Screen.ADD_FRIEND, null);
    }

    @FXML
    private void onRequestsButtonClicked(ActionEvent event) {
        navigator.navigateTo(Screen.FRIEND_REQUESTS, null);
    }

    @FXML
    private void onChatsButtonClicked(ActionEvent event) {
        navigator.navigateTo(Screen.CHAT_LIST, null);
    }

    @FXML
    private void onNotificationsButtonClicked(ActionEvent event) {
        navigator.navigateTo(Screen.NOTIFICATIONS, null);
    }

    @FXML
    private void onContributeButtonClicked(ActionEvent event) {
        navigator.navigateTo(Screen.CONTRIBUTE, null);
    }
}
