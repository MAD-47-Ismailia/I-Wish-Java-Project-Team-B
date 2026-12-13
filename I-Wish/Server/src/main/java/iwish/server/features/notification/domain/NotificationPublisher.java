package iwish.server.features.notification.domain;

import iwish.common.notification.Notification;

/** Sends a freshly saved notification to its recipient while they are online. */
public interface NotificationPublisher {
    void publish(int recipientId, Notification notification);
}
