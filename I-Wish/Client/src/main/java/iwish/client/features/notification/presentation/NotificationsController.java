package iwish.client.features.notification.presentation;

import iwish.client.core.navigation.Navigator;
import iwish.common.notification.Notification;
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

        state.setNotifications(NotificationMockData.notifications());
        showUnread(state.unreadCountProperty().get());
    }

    private void markRead(Notification notification) {
        state.markRead(notification.getNotificationId());
    }

    @FXML
    private void onMarkAllButtonClicked() {
        state.markAllRead();
    }

    private void openAction(Notification notification) {
        infoLabel.setText(NotificationCell.actionFor(notification.getType()) + " opens when that screen is ready.");
        infoLabel.setVisible(true);
        infoLabel.setManaged(true);
    }

    private void showUnread(int count) {
        unreadLabel.setText(count == 0 ? "You're all caught up • Newest first" : count + " unread • Newest first");
        markAllButton.setDisable(count == 0);
    }
}
