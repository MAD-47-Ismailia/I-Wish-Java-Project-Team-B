package iwish.client.features.notification.presentation;

import iwish.client.core.navigation.Navigator;
import iwish.common.notification.Notification;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.ToggleButton;

/**
 * Controller for {@code NotificationsView.fxml}: list, "Unread Only" filter, mark one or all as read.
 */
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

        // TODO: replace with notificationService.listNotifications() when the client core is ready.
        state.setNotifications(NotificationMockData.notifications());
        showUnread(state.unreadCountProperty().get());
    }

    private void markRead(Notification notification) {
        // TODO: notificationService.markNotificationRead(new MarkReadRequest(id, false)), then update the state.
        state.markRead(notification.getNotificationId());
    }

    @FXML
    private void onMarkAllButtonClicked() {
        // TODO: notificationService.markNotificationRead(new MarkReadRequest(0, true)), then update the state.
        state.markAllRead();
    }

    private void openAction(Notification notification) {
        // TODO: open the right screen with navigator.show(...) once those screens exist:
        // FRIEND_REQUEST -> FRIEND_REQUESTS, FRIEND_ACCEPTED -> FRIENDS,
        // GIFT_COMPLETED -> SEND_VIDEO, GIFT_RECEIVED -> VIDEO_PLAYER (needs completionId in Notification).
        infoLabel.setText(NotificationCell.actionFor(notification.getType()) + " opens when that screen is ready.");
        infoLabel.setVisible(true);
        infoLabel.setManaged(true);
    }

    private void showUnread(int count) {
        unreadLabel.setText(count == 0 ? "You're all caught up • Newest first" : count + " unread • Newest first");
        markAllButton.setDisable(count == 0);
    }
}
