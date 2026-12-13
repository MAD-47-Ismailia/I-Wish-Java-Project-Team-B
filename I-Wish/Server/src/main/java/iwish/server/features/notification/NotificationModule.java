package iwish.server.features.notification;

import iwish.common.protocol.MessageType;
import iwish.server.core.db.TransactionConnection;
import iwish.server.core.db.TransactionRunner;
import iwish.server.core.net.RequestDispatcher;
import iwish.server.core.net.SessionRegistry;
import iwish.server.features.notification.api.NotificationApi;
import iwish.server.features.notification.application.ListNotificationsUseCase;
import iwish.server.features.notification.application.MarkReadUseCase;
import iwish.server.features.notification.application.NotificationApiImpl;
import iwish.server.features.notification.application.SessionNotificationPublisher;
import iwish.server.features.notification.data.JdbcNotificationRepository;
import iwish.server.features.notification.domain.NotificationPublisher;
import iwish.server.features.notification.domain.NotificationRepository;
import iwish.server.features.notification.handler.ListNotificationsHandler;
import iwish.server.features.notification.handler.MarkReadHandler;

public class NotificationModule {
    private final NotificationApi api;
    private final ListNotificationsUseCase listNotifications;
    private final MarkReadUseCase markRead;

    /** Saves notifications without pushing them live. */
    public NotificationModule(TransactionRunner tx) {
        this(tx, (NotificationPublisher) null);
    }

    /** Saves notifications and pushes each new one to its recipient when they are online. */
    public NotificationModule(TransactionRunner tx, SessionRegistry sessions) {
        this(tx, new SessionNotificationPublisher(sessions));
    }

    public NotificationModule(TransactionRunner tx, NotificationPublisher publisher) {
        NotificationRepository repo = new JdbcNotificationRepository(new TransactionConnection(tx));
        this.api = new NotificationApiImpl(tx, repo, publisher);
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
