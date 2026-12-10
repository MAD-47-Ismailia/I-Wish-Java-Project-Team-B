package iwish.server.features.notification;

import iwish.common.protocol.MessageType;
import iwish.server.core.db.TransactionConnection;
import iwish.server.core.db.TransactionRunner;
import iwish.server.core.net.RequestDispatcher;
import iwish.server.features.notification.api.NotificationApi;
import iwish.server.features.notification.application.ListNotificationsUseCase;
import iwish.server.features.notification.application.MarkReadUseCase;
import iwish.server.features.notification.application.NotificationApiImpl;
import iwish.server.features.notification.data.JdbcNotificationRepository;
import iwish.server.features.notification.domain.NotificationRepository;
import iwish.server.features.notification.handler.ListNotificationsHandler;
import iwish.server.features.notification.handler.MarkReadHandler;

/**
 * Builds the notification feature. AppContext calls register(...) once and
 * passes getApi() to the features that save notifications.
 */
public class NotificationModule {
    private final NotificationApi api;
    private final ListNotificationsUseCase listNotifications;
    private final MarkReadUseCase markRead;

    public NotificationModule(TransactionRunner tx) {
        NotificationRepository repo = new JdbcNotificationRepository(new TransactionConnection(tx));
        this.api = new NotificationApiImpl(tx, repo);
        this.listNotifications = new ListNotificationsUseCase(tx, repo);
        this.markRead = new MarkReadUseCase(tx, repo);
    }

    public NotificationApi getApi() {
        return api;
    }

    public void register(RequestDispatcher dispatcher) {
        dispatcher.register(MessageType.NOTIFICATION_LIST, new ListNotificationsHandler(listNotifications));
        dispatcher.register(MessageType.NOTIFICATION_MARK_READ, new MarkReadHandler(markRead));
    }
}
