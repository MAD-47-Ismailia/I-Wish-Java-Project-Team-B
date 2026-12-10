package iwish.server.features.auth.handler;

import iwish.common.protocol.ErrorCode;
import iwish.common.protocol.MessageType;
import iwish.common.protocol.Request;
import iwish.common.protocol.Response;
import iwish.server.core.net.ClientHandler;
import iwish.server.core.net.RequestHandler;
import iwish.server.core.net.SessionRegistry;
import iwish.server.features.auth.application.AuthService;
import java.util.Objects;

/**
 * Handles {@link MessageType#AUTH_LOGOUT} requests using the session's user ID.
 */
public final class LogoutHandler implements RequestHandler {

    private final AuthService authService;
    private final SessionRegistry sessionRegistry;

    public LogoutHandler(AuthService authService, SessionRegistry sessionRegistry) {
        this.authService = Objects.requireNonNull(authService, "authService");
        this.sessionRegistry = Objects.requireNonNull(sessionRegistry, "sessionRegistry");
    }

    @Override
    public Response handle(Request request, ClientHandler session) {
        Integer userId = session == null ? null : session.getUserId();
        if (userId == null) {
            return Response.error(
                    MessageType.AUTH_LOGOUT,
                    request.getRequestId(),
                    ErrorCode.NOT_AUTHENTICATED,
                    "Authentication required.");
        }
        authService.logout(userId);
        sessionRegistry.remove(userId, session);
        session.clearAuthenticatedUser();
        return Response.ok(MessageType.AUTH_LOGOUT, request.getRequestId());
    }
}
