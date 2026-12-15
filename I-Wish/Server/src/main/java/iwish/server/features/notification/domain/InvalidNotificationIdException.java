package iwish.server.features.notification.domain;

public class InvalidNotificationIdException extends NotificationException {
    public InvalidNotificationIdException(long id) {
        super("Invalid notification id: " + id);
    }
}