package iwish.client.features.notification.presentation;

import iwish.common.notification.Notification;
import java.util.ArrayList;
import java.util.List;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;

public final class NotificationsState {
    private final ObservableList<Notification> notifications = FXCollections.observableArrayList();
    private final FilteredList<Notification> visibleNotifications = new FilteredList<>(notifications);
    private final BooleanProperty unreadOnly = new SimpleBooleanProperty(false);
    private final IntegerProperty unreadCount = new SimpleIntegerProperty(0);
    private final StringProperty error = new SimpleStringProperty("");

    public NotificationsState() {
        notifications.addListener((ListChangeListener<Notification>) change -> recountUnread());
        unreadOnly.addListener((obs, wasOn, isOn) ->
                visibleNotifications.setPredicate(isOn ? item -> !item.isRead() : null));
    }

    public void setNotifications(List<Notification> items) {
        notifications.setAll(items);
    }

    /** Adds a live notification at the top (newest first). Returns false if it is already listed. */
    public boolean addNotification(Notification item) {
        if (item == null) {
            return false;
        }
        for (Notification existing : notifications) {
            if (existing.getNotificationId() == item.getNotificationId()) {
                return false;
            }
        }
        notifications.add(0, item);
        return true;
    }

    /**
     * Puts the entry at the top, replacing the one with the same id. Used for chat entries so a chat
     * stays a single line whose text and position follow the newest message.
     */
    public void upsertTop(Notification item) {
        if (item == null) {
            return;
        }
        removeById(item.getNotificationId());
        notifications.add(0, item);
    }

    public void removeById(long notificationId) {
        for (int i = 0; i < notifications.size(); i++) {
            if (notifications.get(i).getNotificationId() == notificationId) {
                notifications.remove(i);
                return;
            }
        }
    }

    /** Removes every chat entry (before they are rebuilt from fresh unread counts). */
    public void removeChatItems() {
        notifications.removeIf(ChatNotificationItems::isChat);
    }

    public List<Notification> chatItems() {
        List<Notification> found = new ArrayList<>();
        for (Notification item : notifications) {
            if (ChatNotificationItems.isChat(item)) {
                found.add(item);
            }
        }
        return found;
    }

    public void markRead(long notificationId) {
        for (int i = 0; i < notifications.size(); i++) {
            Notification item = notifications.get(i);
            if (item.getNotificationId() == notificationId && !item.isRead()) {
                notifications.set(i, asRead(item));
                return;
            }
        }
    }

    public void markAllRead() {
        for (int i = 0; i < notifications.size(); i++) {
            Notification item = notifications.get(i);
            if (!item.isRead()) {
                notifications.set(i, asRead(item));
            }
        }
    }

    private static Notification asRead(Notification item) {
        return new Notification(item.getNotificationId(), item.getType(), item.getMessage(), true, item.getRelatedId());
    }

    private void recountUnread() {
        int count = 0;
        for (Notification item : notifications) {
            if (!item.isRead()) {
                count++;
            }
        }
        unreadCount.set(count);
    }

    public ObservableList<Notification> getNotifications() {
        return notifications;
    }

    public ObservableList<Notification> getVisibleNotifications() {
        return visibleNotifications;
    }

    public BooleanProperty unreadOnlyProperty() {
        return unreadOnly;
    }

    public IntegerProperty unreadCountProperty() {
        return unreadCount;
    }

    public StringProperty errorProperty() {
        return error;
    }
}
