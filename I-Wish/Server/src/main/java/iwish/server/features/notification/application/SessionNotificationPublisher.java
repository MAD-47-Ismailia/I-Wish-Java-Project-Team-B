package iwish.server.features.notification.application;

import iwish.common.notification.Notification;
import iwish.common.protocol.MessageType;
import iwish.server.core.net.SessionRegistry;
import iwish.server.features.notification.domain.NotificationPublisher;
import java.util.Objects;

public class SessionNotificationPublisher implements NotificationPublisher {
    private final SessionRegistry sessions;

    public SessionNotificationPublisher(SessionRegistry sessions) {
        this.sessions = Objects.requireNonNull(sessions, "sessions");
    }

    @Override
    public void publish(int recipientId, Notification notification) {
        sessions.pushTo(recipientId, MessageType.EVENT_NOTIFICATION_RECEIVED, notification);
    }
}
