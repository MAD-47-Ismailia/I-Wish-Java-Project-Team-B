package iwish.client.features.wishlist.presentation;

import iwish.client.core.navigation.BackgroundTask;
import iwish.client.core.navigation.ChatRoomArgs;
import iwish.client.core.navigation.NavigationAware;
import iwish.client.core.navigation.Navigator;
import iwish.client.core.navigation.Screen;
import iwish.client.core.navigation.VideoScreenArgs;
import iwish.client.core.presentation.AvatarView;
import iwish.client.core.presentation.Motion;
import iwish.client.core.presentation.ResponsiveLayout;
import iwish.client.features.friends.application.Friend;
import iwish.client.features.wishlist.application.WishlistService;
import iwish.common.wishlist.FriendWishItem;
import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import javafx.beans.binding.Bindings;
import javafx.collections.ListChangeListener;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import org.controlsfx.control.GridCell;
import org.controlsfx.control.GridView;

public final class FriendWishlistController implements NavigationAware<Friend> {

    private static final double FRIEND_CARD_HEIGHT = 212.0;

    private final Navigator navigator;
    private final WishlistService wishlistService;
    private final FriendWishlistState state = new FriendWishlistState();
    private final AvatarView avatarView = new AvatarView(ResponsiveLayout.AVATAR_MEDIUM);
    private final Label presenceDot = new Label();
    private Friend friend;

    @FXML
    private Label titleLabel;

    @FXML
    private Label breadcrumbLabel;

    @FXML
    private StackPane avatarHost;

    @FXML
    private Label friendNameLabel;

    @FXML
    private Label friendMetaLabel;

    @FXML
    private Button directChatButton;

    @FXML
    private ToggleGroup statusFilterGroup;

    @FXML
    private ToggleButton allFilterButton;

    @FXML
    private ToggleButton openFilterButton;

    @FXML
    private ToggleButton fundedFilterButton;

    @FXML
    private ToggleButton boughtFilterButton;

    @FXML
    private Label remainingTotalLabel;

    @FXML
    private GridView<FriendWishItem> friendWishlistGridView;

    @FXML
    private VBox emptyBox;

    @FXML
    private Label emptyTitleLabel;

    @FXML
    private Label emptySubtitleLabel;

    @FXML
    private Label secrecyLabel;

    @FXML
    private Label statusLabel;

    public FriendWishlistController(Navigator navigator, WishlistService wishlistService) {
        this.navigator = Objects.requireNonNull(navigator, "navigator");
        this.wishlistService = Objects.requireNonNull(wishlistService, "wishlistService");
    }

    @FXML
    private void initialize() {
        if (avatarHost != null) {
            avatarHost.getChildren().setAll(avatarView, presenceDot);
            StackPane.setAlignment(presenceDot, Pos.BOTTOM_RIGHT);
        }
        WishlistUiSupport.configureGrid(
                friendWishlistGridView, state.getVisibleItems(), grid -> new FriendWishCardCell());
        friendWishlistGridView.setCellHeight(FRIEND_CARD_HEIGHT);
        WishlistUiSupport.bindStatusLabel(statusLabel, state.statusTextProperty(), state.statusIsErrorProperty());

        configureFilters();
        state.getVisibleItems().addListener((ListChangeListener<FriendWishItem>) change -> refreshEmptyState());
    }

    private void configureFilters() {
        if (statusFilterGroup == null) {
            return;
        }
        allFilterButton.setUserData(FriendWishlistState.StatusFilter.ALL);
        openFilterButton.setUserData(FriendWishlistState.StatusFilter.OPEN);
        fundedFilterButton.setUserData(FriendWishlistState.StatusFilter.FUNDED);
        boughtFilterButton.setUserData(FriendWishlistState.StatusFilter.BOUGHT);
        statusFilterGroup.selectedToggleProperty().addListener((obs, oldToggle, newToggle) -> {
            if (newToggle == null) {
                allFilterButton.setSelected(true);
                state.setFilter(FriendWishlistState.StatusFilter.ALL);
                return;
            }
            Object data = newToggle.getUserData();
            if (data instanceof FriendWishlistState.StatusFilter selected) {
                state.setFilter(selected);
            }
        });
    }

    @Override
    public void onNavigated(Friend friend) {
        this.friend = friend;
        if (friend == null) {
            state.setItems(List.of());
            state.setError("Select a friend first to view their wish list.");
            if (directChatButton != null) {
                directChatButton.setDisable(true);
            }
            return;
        }
        String name = friend.displayName();
        titleLabel.setText(name + "'s Wish List");
        breadcrumbLabel.setText("i-Wish Desktop / Friends / " + name);
        friendNameLabel.setText(name);
        avatarView.setAvatar(friend.avatar(), name);
        presenceDot.getStyleClass().setAll(friend.online() ? "presence-dot-online" : "presence-dot-offline");
        friendMetaLabel.setText((friend.online() ? "Online" : "Offline") + " • " + friend.email());
        secrecyLabel.setText("Owner Secrecy Active — " + name
                + " cannot see contributions, progress, or secret gift chats until a video marks an item Bought.");
        load(friend);
    }

    private void load(Friend target) {
        state.busyProperty().set(true);
        state.setSuccess("Loading " + target.displayName() + "'s wish list...");
        BackgroundTask.run("friend-wishlist-load",
                () -> wishlistService.listFriendWishlist(target.userId()),
                items -> {
                    state.busyProperty().set(false);
                    state.setItems(items);
                    updateSummary(items);
                    refreshEmptyState();
                    state.setSuccess("");
                },
                error -> {
                    state.busyProperty().set(false);
                    state.setError(WishlistUiSupport.errorMessage(error,
                            "Could not load " + target.displayName() + "'s wish list."));
                });
    }

    private void updateSummary(List<FriendWishItem> items) {
        if (remainingTotalLabel != null) {
            remainingTotalLabel.setText("Remaining Across Open: " + WishlistUiSupport.formatPrice(state.totalRemaining()));
        }
        if (friend != null && friendMetaLabel != null) {
            friendMetaLabel.setText((friend.online() ? "Online" : "Offline") + " • " + items.size() + " wishes");
        }
    }

    private void refreshEmptyState() {
        if (state.busyProperty().get()) {
            return;
        }
        boolean empty = state.getVisibleItems().isEmpty();
        if (empty && emptyTitleLabel != null && emptySubtitleLabel != null) {
            if (state.getItems().isEmpty()) {
                String name = friend == null ? "This friend" : friend.displayName();
                emptyTitleLabel.setText("No wishes yet");
                emptySubtitleLabel.setText(name + " has not added any items to their wish list yet.");
            } else {
                emptyTitleLabel.setText("No matching wishes");
                emptySubtitleLabel.setText("Try selecting another status filter above.");
            }
        }
        WishlistUiSupport.toggleEmptyState(emptyBox, friendWishlistGridView, empty);
    }

    @FXML
    private void onDirectChatClicked(ActionEvent event) {
        if (friend == null) {
            return;
        }
        navigator.navigateTo(Screen.CHAT_ROOM,
                ChatRoomArgs.direct(friend.userId(), friend.displayName(), friend.avatar()));
    }

    private void openContribute() {
        navigator.navigateTo(Screen.CONTRIBUTE, null);
    }

    private void openSecretChat(FriendWishItem item) {
        if (friend == null || item == null) {
            return;
        }
        navigator.navigateTo(Screen.CHAT_ROOM,
                ChatRoomArgs.secret(friend.userId(), friend.displayName(), friend.avatar(), item.getWishItemId()));
    }

    private void openVideoScreen(FriendWishItem item) {
        if (item == null) {
            return;
        }
        Screen screen = "BOUGHT".equals(item.getStatus()) ? Screen.VIDEO_PLAYER : Screen.SEND_VIDEO;
        navigator.navigateTo(screen, VideoScreenArgs.forWishItem(item.getWishItemId(), item.getProductName()));
    }

    @FXML
    private void onBackButtonClicked(ActionEvent event) {
        if (!navigator.back()) {
            navigator.show(Screen.FRIENDS);
        }
    }

    private final class FriendWishCardCell extends GridCell<FriendWishItem> {
        private final Label priorityLabel = new Label();
        private final Label statusChip = new Label();
        private final Label nameLabel = new Label();
        private final Label noteLabel = new Label();
        private final Label moneyLabel = new Label();
        private final ProgressBar progressBar = new ProgressBar(0.0);
        private final Button contributeButton = new Button("Contribute");
        private final Button videoButton = new Button("Send Video");
        private final Button secretChatButton = new Button("Secret Chat");
        private final VBox card = new VBox();

        private FriendWishCardCell() {
            priorityLabel.getStyleClass().add("card-chip");
            statusChip.getStyleClass().add("status-chip-open");
            nameLabel.getStyleClass().add("grid-card-title");
            nameLabel.setWrapText(true);
            noteLabel.getStyleClass().add("grid-card-note");
            noteLabel.setWrapText(true);
            moneyLabel.getStyleClass().add("contribution-item-money");
            progressBar.getStyleClass().add("contribution-progress");
            progressBar.setMaxWidth(Double.MAX_VALUE);

            contributeButton.getStyleClass().addAll("primary-button", "card-action-btn");
            videoButton.getStyleClass().addAll("primary-button", "card-action-btn");
            secretChatButton.getStyleClass().addAll("secondary-button", "card-action-btn");
            Motion.attachButtonEffects(contributeButton);
            Motion.attachButtonEffects(videoButton);
            Motion.attachButtonEffects(secretChatButton);

            contributeButton.setOnAction(event -> openContribute());
            videoButton.setOnAction(event -> openVideoScreen(getItem()));
            secretChatButton.setOnAction(event -> openSecretChat(getItem()));

            contributeButton.disableProperty().bind(Bindings.createBooleanBinding(
                    () -> {
                        FriendWishItem current = getItem();
                        return state.busyProperty().get()
                                || current == null
                                || !"OPEN".equals(current.getStatus());
                    },
                    state.busyProperty(),
                    itemProperty()));

            videoButton.disableProperty().bind(state.busyProperty());

            secretChatButton.disableProperty().bind(Bindings.createBooleanBinding(
                    () -> state.busyProperty().get() || getItem() == null || friend == null,
                    state.busyProperty(),
                    itemProperty()));

            Region topSpacer = new Region();
            HBox.setHgrow(topSpacer, Priority.ALWAYS);
            HBox top = new HBox(8, priorityLabel, topSpacer, statusChip);
            top.setAlignment(Pos.CENTER_LEFT);

            Region vSpacer = new Region();
            VBox.setVgrow(vSpacer, Priority.ALWAYS);

            Region buttonSpacer = new Region();
            HBox.setHgrow(buttonSpacer, Priority.ALWAYS);
            HBox bottom = new HBox(8, buttonSpacer, secretChatButton, contributeButton, videoButton);
            bottom.setAlignment(Pos.CENTER_LEFT);

            card.getStyleClass().add("grid-card");
            card.getChildren().addAll(top, nameLabel, noteLabel, vSpacer, moneyLabel, progressBar, bottom);
            card.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        }

        @Override
        protected void updateItem(FriendWishItem item, boolean empty) {
            super.updateItem(item, empty);
            if (empty || item == null) {
                setText(null);
                setGraphic(null);
                return;
            }
            priorityLabel.setText("Priority " + item.getPriority());
            statusChip.setText(item.getStatus());
            WishlistUiSupport.applyStatusChipStyle(statusChip, item.getStatus());
            nameLabel.setText(item.getProductName());
            String note = item.getNote();
            noteLabel.setText(note == null || note.isBlank() ? "No note added." : note);

            BigDecimal collected = item.getCollected() == null ? BigDecimal.ZERO : item.getCollected();
            BigDecimal remaining = FriendWishlistState.remainingFor(item);
            moneyLabel.setText(WishlistUiSupport.formatPrice(collected) + " of "
                    + WishlistUiSupport.formatPrice(item.getTargetPrice())
                    + "  ·  " + WishlistUiSupport.formatPrice(remaining) + " left");
            Motion.animateProgress(progressBar, FriendWishlistState.progressFor(item));

            String status = item.getStatus();
            boolean showVideo = "FUNDED".equals(status) || "BOUGHT".equals(status);
            contributeButton.setVisible(!showVideo);
            contributeButton.setManaged(!showVideo);
            videoButton.setVisible(showVideo);
            videoButton.setManaged(showVideo);
            if (showVideo) {
                videoButton.setText("BOUGHT".equals(status) ? "Watch Video" : "Send Video");
            }

            setText(null);
            setGraphic(card);
        }
    }
}
