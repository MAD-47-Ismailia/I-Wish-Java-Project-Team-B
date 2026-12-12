package iwish.client.features.notification.presentation;

import iwish.client.core.navigation.ChatRoomArgs;
import iwish.client.core.navigation.Navigator;
import iwish.client.core.navigation.Screen;
import iwish.common.notification.Notification;
import java.util.Objects;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.ToggleButton;

public final class NotificationsController {
    private final Navigator navigator;
    private final NotificationsState state = new NotificationsState();

    @FXML
    private ListView<Notification> notificationList;

    @FXML
    private Label unreadLabel;

    @FXML
    private Label emptyLabel;

    @FXML
    private Label errorLabel;

    @FXML
    private Label infoLabel;

    @FXML
    private Button markAllButton;

    @FXML
    private ToggleButton unreadOnlyToggle;

    public NotificationsController() {
        this(null);
    }

    public NotificationsController(Navigator navigator) {
        this.navigator = navigator;
    }

    @FXML
    private void initialize() {
        notificationList.setItems(state.getVisibleNotifications());
        notificationList.setCellFactory(list -> new NotificationCell(this::markRead, this::openAction));
        notificationList.setPlaceholder(emptyLabel);
        errorLabel.textProperty().bind(state.errorProperty());
        unreadOnlyToggle.selectedProperty().bindBidirectional(state.unreadOnlyProperty());

        state.unreadCountProperty().addListener((obs, oldCount, newCount) -> showUnread(newCount.intValue()));

        // TODO(server): load live notifications from server NotificationService.
        state.setNotifications(NotificationMockData.notifications());
        showUnread(state.unreadCountProperty().get());
    }

    private void markRead(Notification notification) {
        // TODO(server): call NotificationService.markRead(notification.getNotificationId()).
        state.markRead(notification.getNotificationId());
    }

    @FXML
    private void onMarkAllButtonClicked() {
        state.markAllRead();
    }

    private void openAction(Notification notification) {
        if (notification == null || navigator == null) {
            return;
        }
        String type = notification.getType() == null ? "" : notification.getType();
        switch (type) {
            case "FRIEND_REQUEST" -> navigator.navigateTo(Screen.FRIEND_REQUESTS, null);
            case "FRIEND_ACCEPTED" -> navigator.navigateTo(
                    Screen.CHAT_ROOM,
                    ChatRoomArgs.direct(3, extractActorName(notification.getMessage(), "Friend"), null));
            case "GIFT_RECEIVED" -> navigator.navigateTo(
                    Screen.CHAT_ROOM,
                    ChatRoomArgs.direct(2, extractActorName(notification.getMessage(), "Friend"), null));
            case "GIFT_COMPLETED" -> navigator.navigateTo(
                    Screen.CHAT_ROOM,
                    ChatRoomArgs.secret(1, "Gift Celebration", null, (int) notification.getNotificationId()));
            case "CONTRIBUTION_REFUNDED" -> navigator.navigateTo(Screen.CONTRIBUTE, null);
            default -> {
                infoLabel.setText(NotificationCell.actionFor(type) + " opened.");
                infoLabel.setVisible(true);
                infoLabel.setManaged(true);
            }
        }
    }

    private static String extractActorName(String message, String fallback) {
        if (message == null || message.isBlank()) {
            return fallback;
        }
        String firstWord = message.trim().split("\\s+")[0];
        int apostrophe = firstWord.indexOf('\'');
        String cleaned = apostrophe > 0 ? firstWord.substring(0, apostrophe) : firstWord;
        return cleaned.isBlank() ? Objects.requireNonNullElse(fallback, "Friend") : cleaned;
    }

    private void showUnread(int count) {
        unreadLabel.setText(count == 0 ? "You're all caught up • Newest first" : count + " unread • Newest first");
        markAllButton.setDisable(count == 0);
    }
}
