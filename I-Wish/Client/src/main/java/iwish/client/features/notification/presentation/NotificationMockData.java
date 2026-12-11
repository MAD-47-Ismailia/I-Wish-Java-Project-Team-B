package iwish.client.features.notification.presentation;

import iwish.common.notification.Notification;
import java.util.List;


final class NotificationMockData {

    private NotificationMockData() {
    }

    static List<Notification> notifications() {
        return List.of(
                new Notification(1, "GIFT_COMPLETED", "Your friends fully funded the wireless headphones.", false),
                new Notification(2, "FRIEND_REQUEST", "Eslam sent you a friend request.", false),
                new Notification(3, "GIFT_RECEIVED", "Mariam's gift was completed. Send her a video!", false),
                new Notification(4, "FRIEND_ACCEPTED", "Abdelrahman accepted your friend request.", true),
                new Notification(5, "CONTRIBUTION_REFUNDED", "Your 150 EGP contribution was refunded.", true));
    }
}
