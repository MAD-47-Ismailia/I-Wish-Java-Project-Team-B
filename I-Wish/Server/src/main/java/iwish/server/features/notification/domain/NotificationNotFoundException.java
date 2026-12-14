package iwish.server.features.notification.domain;

public class NotificationNotFoundException extends NotificationException {
    public NotificationNotFoundException(long id) {
        super("Notification not found: " + id);
    }
}