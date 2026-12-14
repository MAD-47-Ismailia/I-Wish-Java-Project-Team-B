package iwish.client.features.notification.presentation;

final class NotificationActions {
    private NotificationActions() {
    }

    static boolean hasAction(String type) {
        return !"CONTRIBUTION_REFUNDED".equals(type);
    }
}
