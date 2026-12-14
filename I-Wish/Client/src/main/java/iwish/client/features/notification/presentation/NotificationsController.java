package iwish.client.features.notification.presentation;

import iwish.client.core.event.EventBus;
import iwish.client.core.navigation.BackgroundTask;
import iwish.client.core.navigation.Navigator;
import iwish.client.core.navigation.Screen;
import iwish.client.core.navigation.ScreenLifecycle;
import iwish.client.core.navigation.VideoScreenArgs;
import iwish.client.features.notification.application.NotificationService;
import iwish.common.notification.Notification;
import iwish.common.protocol.Event;
import iwish.common.protocol.MessageType;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.function.Consumer;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.ToggleButton;

public final class NotificationsController implements ScreenLifecycle {
    private final Navigator navigator;
    private final NotificationService notificationService;
    private final EventBus eventBus;
    private final NotificationsState state = new NotificationsState();
    private Runnable notificationReceivedUnsub;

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

    public NotificationsController(Navigator navigator, NotificationService notificationService, EventBus eventBus) {
        this.navigator = navigator;
        this.notificationService = notificationService;
        this.eventBus = eventBus;
    }

    @FXML
    private void initialize() {
        notificationList.setItems(state.getVisibleNotifications());
        notificationList.setCellFactory(list -> new NotificationCell(this::markRead, this::openAction));
        notificationList.setPlaceholder(emptyLabel);
        errorLabel.textProperty().bind(state.errorProperty());
        unreadOnlyToggle.selectedProperty().bindBidirectional(state.unreadOnlyProperty());

        state.unreadCountProperty().addListener((obs, oldCount, newCount) -> showUnread(newCount.intValue()));

        showUnread(state.unreadCountProperty().get());
        subscribeToNewNotifications();
        loadNotifications();
    }

    @Override
    public void onLeave() {
        if (notificationReceivedUnsub != null) {
            notificationReceivedUnsub.run();
            notificationReceivedUnsub = null;
        }
    }

    private void subscribeToNewNotifications() {
        onLeave();
        if (eventBus == null) {
            return;
        }
        notificationReceivedUnsub = eventBus.subscribe(MessageType.EVENT_NOTIFICATION_RECEIVED, new Consumer<Event>() {
            @Override
            public void accept(Event event) {
                if (!(event.getPayload() instanceof Notification notification)) {
                    return;
                }
                Platform.runLater(new Runnable() {
                    @Override
                    public void run() {
                        state.addNotification(notification);
                    }
                });
            }
        });
    }

    private void loadNotifications() {
        state.errorProperty().set("");
        BackgroundTask.run("notifications-load",
                new Callable<List<Notification>>() {
                    @Override
                    public List<Notification> call() {
                        return notificationService.listNotifications();
                    }
                },
                new Consumer<List<Notification>>() {
                    @Override
                    public void accept(List<Notification> notifications) {
                        state.setNotifications(notifications);
                    }
                },
                new Consumer<Throwable>() {
                    @Override
                    public void accept(Throwable failure) {
                        state.errorProperty().set(messageOf(failure));
                    }
                });
    }

    private void markRead(Notification notification) {
        if (notification == null || notification.isRead()) {
            return;
        }
        final long notificationId = notification.getNotificationId();
        BackgroundTask.run("notifications-mark-read",
                new Callable<Boolean>() {
                    @Override
                    public Boolean call() {
                        return notificationService.markRead(notificationId);
                    }
                },
                new Consumer<Boolean>() {
                    @Override
                    public void accept(Boolean changed) {
                        state.markRead(notificationId);
                    }
                },
                new Consumer<Throwable>() {
                    @Override
                    public void accept(Throwable failure) {
                        state.errorProperty().set(messageOf(failure));
                    }
                });
    }

    @FXML
    private void onMarkAllButtonClicked() {
        markAllButton.setDisable(true);
        BackgroundTask.run("notifications-mark-all-read",
                new Callable<Integer>() {
                    @Override
                    public Integer call() {
                        return notificationService.markAllRead();
                    }
                },
                new Consumer<Integer>() {
                    @Override
                    public void accept(Integer changed) {
                        state.markAllRead();
                        showUnread(state.unreadCountProperty().get());
                    }
                },
                new Consumer<Throwable>() {
                    @Override
                    public void accept(Throwable failure) {
                        showUnread(state.unreadCountProperty().get());
                        state.errorProperty().set(messageOf(failure));
                    }
                });
    }

    private void openAction(Notification notification) {
        if (notification == null || navigator == null) {
            return;
        }
        markRead(notification);
        String type = notification.getType() == null ? "" : notification.getType();
        switch (type) {
            case "FRIEND_REQUEST":
                navigator.navigateTo(Screen.FRIEND_REQUESTS, null);
                break;
            case "FRIEND_ACCEPTED":
                navigator.navigateTo(Screen.FRIENDS, null);
                break;
            case "GIFT_COMPLETED":
                if (notification.getRelatedId() != null) {
                    navigator.navigateTo(Screen.SEND_VIDEO,
                            VideoScreenArgs.forCompletion(
                                    notification.getRelatedId().intValue(), notification.getMessage()));
                } else {
                    infoLabel.setText("Open your friend's wish list to send the gift video.");
                    infoLabel.setVisible(true);
                    infoLabel.setManaged(true);
                }
                break;
            case "GIFT_RECEIVED":
                if (notification.getRelatedId() != null) {
                    navigator.navigateTo(Screen.VIDEO_PLAYER,
                            VideoScreenArgs.forCompletion(
                                    notification.getRelatedId().intValue(), notification.getMessage()));
                } else {
                    navigator.navigateTo(Screen.WISHLIST, null);
                }
                break;
            default:
                infoLabel.setText(NotificationCell.actionFor(type) + " is not available yet.");
                infoLabel.setVisible(true);
                infoLabel.setManaged(true);
                break;
        }
    }

    private static String messageOf(Throwable failure) {
        if (failure != null && failure.getMessage() != null && !failure.getMessage().isBlank()) {
            return failure.getMessage();
        }
        return NotificationService.MSG_SERVER_ERROR;
    }

    private void showUnread(int count) {
        unreadLabel.setText(count == 0 ? "You're all caught up • Newest first" : count + " unread • Newest first");
        markAllButton.setDisable(count == 0);
    }
}
