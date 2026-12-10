package iwish.server.features.notification.handler;

import iwish.common.notification.Notification;
import iwish.common.protocol.Request;
import iwish.common.protocol.Response;
import iwish.server.core.net.ClientHandler;
import iwish.server.core.net.RequestHandler;
import iwish.server.features.notification.application.ListNotificationsUseCase;
import iwish.server.features.notification.domain.NotificationRow;
import java.util.ArrayList;

/** NOTIFICATION_LIST: no payload, answer ArrayList of Notification (newest first). */
public class ListNotificationsHandler implements RequestHandler {
    private final ListNotificationsUseCase useCase;

    public ListNotificationsHandler(ListNotificationsUseCase useCase) {
        this.useCase = useCase;
    }

    @Override
    public Response handle(Request request, ClientHandler session) {
        int userId = session.getUserId();
        ArrayList<Notification> result = new ArrayList<>();
        for (NotificationRow row : useCase.list(userId)) {
            result.add(new Notification(row.getNotificationId(), row.getType().name(),
                    row.getMessage(), row.isRead()));
        }
        return Response.ok(request.getType(), request.getRequestId(), result);
    }
}
