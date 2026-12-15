package iwish.server.features.notification.handler;

import iwish.common.notification.MarkReadRequest;
import iwish.common.protocol.ErrorCode;
import iwish.common.protocol.Request;
import iwish.common.protocol.Response;
import iwish.server.core.net.ClientHandler;
import iwish.server.core.net.RequestHandler;
import iwish.server.features.notification.application.MarkReadUseCase;
import iwish.server.features.notification.domain.InvalidNotificationIdException;
import iwish.server.features.notification.domain.NotificationNotFoundException;

public class MarkReadHandler implements RequestHandler {
    private final MarkReadUseCase useCase;

    public MarkReadHandler(MarkReadUseCase useCase) {
        this.useCase = useCase;
    }

    @Override
    public Response handle(Request request, ClientHandler session) {
        if (!(request.getPayload() instanceof MarkReadRequest)) {
            return Response.error(request.getType(), request.getRequestId(),
                    ErrorCode.VALIDATION_FAILED, "Malformed request");
        }
        MarkReadRequest payload = (MarkReadRequest) request.getPayload();
        int userId = session.getUserId();
        try {
            int changed;
            if (payload.isAll()) {
                changed = useCase.markAllRead(userId);
            } else if (useCase.markRead(userId, payload.getNotificationId())) {
                changed = 1;
            } else {
                changed = 0;
            }
            return Response.ok(request.getType(), request.getRequestId(), changed);
        } catch (NotificationNotFoundException e) {
            return Response.error(request.getType(), request.getRequestId(),
                    ErrorCode.NOT_FOUND, "Notification not found");
        } catch (InvalidNotificationIdException e) {
            return Response.error(request.getType(), request.getRequestId(),
                    ErrorCode.VALIDATION_FAILED, e.getMessage());
        }
    }
}
