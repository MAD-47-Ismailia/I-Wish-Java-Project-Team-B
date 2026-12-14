package iwish.client.features.friends.presentation;

import iwish.client.core.event.EventBus;
import iwish.client.core.navigation.BackgroundTask;
import iwish.client.core.navigation.ChatRoomArgs;
import iwish.client.core.navigation.Navigator;
import iwish.client.core.navigation.Screen;
import iwish.client.core.navigation.ScreenLifecycle;
import iwish.client.core.presentation.AvatarView;
import iwish.client.core.presentation.DialogStyle;
import iwish.client.core.presentation.Motion;
import iwish.client.core.presentation.ResponsiveLayout;
import iwish.client.features.friends.application.Birthdays;
import iwish.client.features.friends.application.Friend;
import iwish.client.features.friends.application.FriendsService;
import iwish.common.chat.PresenceChange;
import iwish.common.protocol.MessageType;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import javafx.application.Platform;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.control.TextField;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import org.controlsfx.control.GridCell;
import org.controlsfx.control.GridView;

public final class FriendsController implements ScreenLifecycle {

    private final Navigator navigator;
    private final FriendsService friendsService;
    private final EventBus eventBus;
    private Runnable presenceChangedUnsub;
    private final FriendsState state = new FriendsState();
    private final ObjectProperty<Friend> selectedFriend = new SimpleObjectProperty<>();

    @FXML
    private VBox pageRoot;

    @FXML
    private TextField searchField;

    @FXML
    private GridView<Friend> friendsGridView;

    @FXML
    private Label emptyLabel;

    @FXML
    private Label onlineCountLabel;

    @FXML
    private Label errorLabel;

    @FXML
    private Button wishlistButton;

    @FXML
    private Button chatButton;

    @FXML
    private Button removeButton;

    public FriendsController(Navigator navigator, FriendsService friendsService, EventBus eventBus) {
        this.navigator = Objects.requireNonNull(navigator, "navigator");
        this.friendsService = Objects.requireNonNull(friendsService, "friendsService");
        this.eventBus = eventBus;
    }

    @FXML
    private void initialize() {
        searchField.textProperty().bindBidirectional(state.searchTextProperty());
        errorLabel.textProperty().bind(state.errorProperty());

        friendsGridView.setItems(state.getVisibleFriends());
        friendsGridView.setHorizontalCellSpacing(ResponsiveLayout.GRID_CELL_SPACING);
        friendsGridView.setVerticalCellSpacing(ResponsiveLayout.GRID_CELL_SPACING);
        friendsGridView.setCellHeight(ResponsiveLayout.FRIEND_CARD_HEIGHT);
        friendsGridView.setCellFactory(grid -> new FriendGridCell());
        friendsGridView.widthProperty().addListener((obs, o, newW) -> updateGridCellWidth(newW.doubleValue()));
        updateGridCellWidth(ResponsiveLayout.FRIEND_CARD_MIN_WIDTH * 2);

        removeButton.disableProperty().bind(selectedFriend.isNull().or(state.busyProperty()));
        if (wishlistButton != null) {
            wishlistButton.disableProperty().bind(selectedFriend.isNull().or(state.busyProperty()));
        }
        if (chatButton != null) {
            chatButton.disableProperty().bind(selectedFriend.isNull().or(state.busyProperty()));
        }
        subscribeToPresence();
        load();
    }

    @Override
    public void onLeave() {
        if (presenceChangedUnsub != null) {
            presenceChangedUnsub.run();
            presenceChangedUnsub = null;
        }
    }

    private void subscribeToPresence() {
        onLeave();
        if (eventBus == null) {
            return;
        }
        presenceChangedUnsub = eventBus.subscribe(MessageType.EVENT_PRESENCE_CHANGED, event -> {
            if (!(event.getPayload() instanceof PresenceChange change)) {
                return;
            }
            Platform.runLater(() -> applyPresence(change));
        });
    }

    private void applyPresence(PresenceChange change) {
        Friend updated = state.setOnline(change.getUserId(), change.isOnline());
        if (updated == null) {
            return;
        }
        onlineCountLabel.setText(state.onlineCount() + " Online");
        friendsGridView.setItems(null);
        friendsGridView.setItems(state.getVisibleFriends());
        Friend selected = selectedFriend.get();
        if (selected != null && selected.userId() == updated.userId()) {
            selectedFriend.set(updated);
        }
    }

    private void updateGridCellWidth(double width) {
        if (width <= 0) {
            return;
        }
        friendsGridView.setCellWidth(ResponsiveLayout.computeGridCellWidth(
                width, ResponsiveLayout.FRIEND_CARD_MIN_WIDTH, ResponsiveLayout.GRID_CELL_SPACING));
    }

    private void load() {
        BackgroundTask.run("friends-load", friendsService::listFriends, this::show,
                error -> state.errorProperty().set("Could not load your friends."));
    }

    private void show(List<Friend> friends) {
        state.setFriends(friends);
        onlineCountLabel.setText(state.onlineCount() + " Online");
        boolean empty = state.getVisibleFriends().isEmpty();
        emptyLabel.setVisible(empty);
        emptyLabel.setManaged(empty);
        selectedFriend.set(null);
    }

    private void openChatWith(Friend friend) {
        if (friend == null) {
            return;
        }
        navigator.navigateTo(Screen.CHAT_ROOM, ChatRoomArgs.direct(
                friend.userId(), friend.displayName(), friend.avatar()));
    }

    @FXML
    private void onWishlistButtonClicked(ActionEvent event) {
        Friend friend = selectedFriend.get();
        if (friend != null) {
            navigator.navigateTo(Screen.FRIEND_WISHLIST, friend);
        }
    }

    @FXML
    private void onChatButtonClicked(ActionEvent event) {
        openChatWith(selectedFriend.get());
    }

    @FXML
    private void onRemoveButtonClicked(ActionEvent event) {
        Friend friend = selectedFriend.get();
        if (friend == null || state.busyProperty().get()) {
            return;
        }
        Alert alert = DialogStyle.confirmation(
                pageRoot,
                "Remove Friend",
                "Remove \"" + friend.displayName() + "\" from your friends?",
                "You will no longer see each other's wish lists, and any active contributions between you will be refunded.",
                "Remove",
                true);
        Optional<ButtonType> choice = alert.showAndWait();
        if (choice.isEmpty() || choice.get().getButtonData() != ButtonBar.ButtonData.OK_DONE) {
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
        navigator.navigateTo(Screen.ADD_FRIEND, null);
    }

    @FXML
    private void onBackButtonClicked(ActionEvent event) {
        if (!navigator.back()) {
            navigator.show(Screen.HOME);
        }
    }

    private final class FriendGridCell extends GridCell<Friend> {
        private final AvatarView avatar = new AvatarView(ResponsiveLayout.AVATAR_MEDIUM);
        private final Label dot = new Label();
        private final Label nameLabel = new Label();
        private final Label emailLabel = new Label();
        private final Label statusLabel = new Label();
        private final Label birthdayLabel = new Label();
        private final Button messageBtn = new Button("Chat");
        private final HBox card = new HBox(12.0);

        private FriendGridCell() {
            nameLabel.getStyleClass().add("contact-name");
            emailLabel.getStyleClass().add("contact-presence");
            statusLabel.getStyleClass().add("contact-presence");
            birthdayLabel.managedProperty().bind(birthdayLabel.visibleProperty());
            messageBtn.getStyleClass().add("secondary-button");
            messageBtn.setMinWidth(Region.USE_PREF_SIZE);
            Motion.attachButtonEffects(messageBtn);

            messageBtn.setOnAction(event -> {
                Friend item = getItem();
                if (item != null) {
                    selectedFriend.set(item);
                    openChatWith(item);
                }
            });

            StackPane avatarWithDot = new StackPane(avatar, dot);
            StackPane.setAlignment(dot, Pos.BOTTOM_RIGHT);

            VBox info = new VBox(2.0, nameLabel, emailLabel, statusLabel, birthdayLabel);
            info.setMinWidth(0);
            HBox.setHgrow(info, Priority.ALWAYS);

            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.SOMETIMES);

            card.setAlignment(Pos.CENTER_LEFT);
            card.getStyleClass().addAll("grid-card", "friend-grid-card");
            card.getChildren().addAll(avatarWithDot, info, spacer, messageBtn);
            card.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);

            card.setOnMouseClicked(event -> {
                Friend item = getItem();
                if (item == null) {
                    return;
                }
                selectedFriend.set(item);
                if (event.getButton() == MouseButton.PRIMARY && event.getClickCount() == 2) {
                    openChatWith(item);
                }
            });

            selectedFriend.addListener((obs, oldF, newF) -> updateSelectionStyle(newF));
        }

        private void updateSelectionStyle(Friend active) {
            Friend current = getItem();
            boolean isSelected = current != null && active != null && current.userId() == active.userId();
            if (isSelected) {
                if (!card.getStyleClass().contains("grid-card-selected")) {
                    card.getStyleClass().add("grid-card-selected");
                }
            } else {
                card.getStyleClass().remove("grid-card-selected");
            }
        }

        @Override
        protected void updateItem(Friend friend, boolean empty) {
            super.updateItem(friend, empty);
            if (empty || friend == null) {
                setText(null);
                setGraphic(null);
                return;
            }
            avatar.setAvatar(friend.avatar(), friend.displayName());
            dot.getStyleClass().setAll(friend.online() ? "presence-dot-online" : "presence-dot-offline");
            nameLabel.setText(friend.displayName());
            emailLabel.setText(friend.email());
            statusLabel.setText(friend.online() ? "Online" : "Offline");
            LocalDate today = LocalDate.now();
            int days = Birthdays.daysUntil(friend.birthDate(), today);
            birthdayLabel.setText(Birthdays.label(friend.birthDate(), today));
            birthdayLabel.setVisible(days >= 0);
            birthdayLabel.getStyleClass().setAll("label",
                    days >= 0 && days <= Birthdays.SOON_DAYS ? "birthday-soon" : "contact-presence");
            updateSelectionStyle(selectedFriend.get());
            setText(null);
            setGraphic(card);
        }
    }
}
