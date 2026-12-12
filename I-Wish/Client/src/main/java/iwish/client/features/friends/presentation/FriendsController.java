package iwish.client.features.friends.presentation;

import iwish.client.core.navigation.BackgroundTask;
import iwish.client.core.navigation.Navigator;
import iwish.client.core.navigation.Screen;
import iwish.client.features.friends.application.Friend;
import iwish.client.features.friends.application.FriendsService;
import java.util.List;
import java.util.Objects;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;

public final class FriendsController {

    private final Navigator navigator;
    private final FriendsService friendsService;
    private final FriendsState state = new FriendsState();

    @FXML
    private TextField searchField;

    @FXML
    private ListView<Friend> friendsListView;

    @FXML
    private Label emptyLabel;

    @FXML
    private Label onlineCountLabel;

    @FXML
    private Label errorLabel;

    @FXML
    private Button removeButton;

    public FriendsController(Navigator navigator, FriendsService friendsService) {
        this.navigator = Objects.requireNonNull(navigator, "navigator");
        this.friendsService = Objects.requireNonNull(friendsService, "friendsService");
    }

    @FXML
    private void initialize() {
        searchField.textProperty().bindBidirectional(state.searchTextProperty());
        errorLabel.textProperty().bind(state.errorProperty());
        friendsListView.setItems(state.getVisibleFriends());
        friendsListView.setCellFactory(list -> new FriendListCell());
        friendsListView.setPlaceholder(emptyLabel);
        removeButton.disableProperty().bind(
                friendsListView.getSelectionModel().selectedItemProperty().isNull().or(state.busyProperty()));
        load();
    }

    private void load() {
        BackgroundTask.run("friends-load", friendsService::listFriends, this::show,
                error -> state.errorProperty().set("Could not load your friends."));
    }

    private void show(List<Friend> friends) {
        state.setFriends(friends);
        onlineCountLabel.setText(state.onlineCount() + " Online");
    }

    @FXML
    private void onRemoveButtonClicked(ActionEvent event) {
        Friend friend = friendsListView.getSelectionModel().getSelectedItem();
        if (friend == null) {
            return;
        }
        state.busyProperty().set(true);
        state.errorProperty().set("");
        BackgroundTask.run("friends-remove",
                () -> {
                    friendsService.removeFriend(friend.userId());
                    return friendsService.listFriends();
                },
                friends -> {
                    state.busyProperty().set(false);
                    show(friends);
                },
                error -> {
                    state.busyProperty().set(false);
                    state.errorProperty().set("Could not remove " + friend.displayName() + ".");
                });
    }

    @FXML
    private void onAddFriendButtonClicked(ActionEvent event) {
        navigator.show(Screen.ADD_FRIEND);
    }

    @FXML
    private void onBackButtonClicked(ActionEvent event) {
        navigator.show(Screen.HOME);
    }
}
