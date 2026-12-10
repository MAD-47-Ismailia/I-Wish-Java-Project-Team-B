package iwish.server.core.net;

import iwish.common.protocol.ErrorCode;
import iwish.common.protocol.MessageType;
import iwish.common.protocol.Request;
import iwish.common.protocol.Response;
import java.util.EnumSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;


public final class RequestDispatcher {

    private static final Logger LOGGER = Logger.getLogger(RequestDispatcher.class.getName());

    private static final Set<MessageType> PUBLIC_TYPES = EnumSet.of(
            MessageType.SYSTEM_PING,
            MessageType.AUTH_REGISTER,
            MessageType.AUTH_LOGIN
    );

    private final Map<MessageType, RequestHandler> handlers = new ConcurrentHashMap<>();

  
    public void register(MessageType type, RequestHandler handler) {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(handler, "handler");
        handlers.put(type, handler);
    }

  
    public Response dispatch(Request request, ClientHandler session) {
        if (request == null || request.getType() == null
                || request.getRequestId() == null || request.getRequestId().isBlank()) {
            MessageType type = request == null ? null : request.getType();
            String requestId = request == null ? null : request.getRequestId();
            return Response.error(type, requestId, ErrorCode.VALIDATION_FAILED, "Malformed request");
        }

        MessageType type = request.getType();
        String requestId = request.getRequestId();

        RequestHandler handler = handlers.get(type);
        if (handler == null) {
            return Response.error(type, requestId, ErrorCode.NOT_FOUND, "Unsupported request type: " + type);
        }

        if (!PUBLIC_TYPES.contains(type) && (session == null || !session.isAuthenticated())) {
            return Response.error(type, requestId, ErrorCode.NOT_AUTHENTICATED, "Authentication required");
        }

        try {
            Response response = handler.handle(request, session);
            if (response == null) {
                return Response.error(type, requestId, ErrorCode.SERVER_ERROR, "Handler returned no response");
            }
            return response;
        } catch (Exception ex) {
            LOGGER.log(Level.WARNING, "Unhandled error while processing " + type, ex);
            return Response.error(type, requestId, ErrorCode.SERVER_ERROR, "Internal server error");
        }
    }
}
