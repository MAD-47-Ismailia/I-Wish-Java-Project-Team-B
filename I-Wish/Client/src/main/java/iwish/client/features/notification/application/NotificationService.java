package iwish.client.features.notification.application;

import iwish.client.core.network.ServerTransport;
import iwish.client.core.network.ServiceException;
import iwish.client.core.network.UserMessages;
import iwish.common.notification.MarkReadRequest;
import iwish.common.notification.Notification;
import iwish.common.protocol.ErrorCode;
import iwish.common.protocol.MessageType;
import iwish.common.protocol.Request;
import iwish.common.protocol.Response;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class NotificationService {

    public static final String MSG_NOT_SIGNED_IN = "Please sign in first.";
    public static final String MSG_INVALID_ID = "This notification is no longer available.";
    public static final String MSG_SERVER_ERROR = UserMessages.GENERIC;

    private final ServerTransport connection;

    public NotificationService(ServerTransport connection) {
        this.connection = Objects.requireNonNull(connection, "connection");
    }

    public List<Notification> listNotifications() {
        Response response = connection.send(Request.of(MessageType.NOTIFICATION_LIST));
        checkSuccess(response);
        if (!(response.getPayload() instanceof List<?> items)) {
            throw new ServiceException(ErrorCode.SERVER_ERROR, MSG_SERVER_ERROR);
        }
        List<Notification> notifications = new ArrayList<>();
        for (Object item : items) {
            if (item instanceof Notification notification) {
                notifications.add(notification);
            }
        }
        return notifications;
    }

    public boolean markRead(long notificationId) {
        return sendMarkRead(new MarkReadRequest(notificationId, false)) > 0;
    }

    public int markAllRead() {
        return sendMarkRead(new MarkReadRequest(0, true));
    }

    private int sendMarkRead(MarkReadRequest payload) {
        Response response = connection.send(Request.of(MessageType.NOTIFICATION_MARK_READ, payload));
        checkSuccess(response);
        if (response.getPayload() instanceof Integer changed) {
            return changed;
        }
        return 0;
    }

    private static void checkSuccess(Response response) {
        if (response.isSuccess()) {
            return;
        }
        ErrorCode code = response.getError();
        if (code == null) {
            throw new ServiceException(ErrorCode.SERVER_ERROR, MSG_SERVER_ERROR);
        }
        switch (code) {
            case NOT_AUTHENTICATED:
                throw new ServiceException(code, MSG_NOT_SIGNED_IN);
            case VALIDATION_FAILED:
                throw new ServiceException(code, MSG_INVALID_ID);
            default:
                throw new ServiceException(code, MSG_SERVER_ERROR);
        }
    }
}
