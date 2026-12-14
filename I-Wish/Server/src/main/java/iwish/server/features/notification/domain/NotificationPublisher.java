package iwish.server.features.notification.domain;

import iwish.common.notification.Notification;

public interface NotificationPublisher {
    void publish(int recipientId, Notification notification);
}
