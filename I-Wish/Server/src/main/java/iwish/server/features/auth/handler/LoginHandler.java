package iwish.server.features.auth.handler;

import iwish.common.auth.LoginRequest;
import iwish.common.auth.User;
import iwish.common.protocol.ErrorCode;
import iwish.common.protocol.MessageType;
import iwish.common.protocol.Request;
import iwish.common.protocol.Response;
import iwish.server.core.net.ClientHandler;
import iwish.server.core.net.RequestHandler;
import iwish.server.core.net.SessionRegistry;
import iwish.server.features.auth.application.AuthService;
import java.util.Objects;

public final class LoginHandler implements RequestHandler {
    private final AuthService authService;
    private final SessionRegistry sessionRegistry;

    public LoginHandler(AuthService authService, SessionRegistry sessionRegistry) {
        this.authService = Objects.requireNonNull(authService, "authService");
        this.sessionRegistry = Objects.requireNonNull(sessionRegistry, "sessionRegistry");
    }

    @Override
    public Response handle(Request request, ClientHandler session) {
        if (!(request.getPayload() instanceof LoginRequest payload)) {
            return Response.error(
                    MessageType.AUTH_LOGIN,
                    request.getRequestId(),
                    ErrorCode.INVALID_CREDENTIALS,
                    AuthService.INVALID_CREDENTIALS_MESSAGE);
        }
        try {
            User user = authService.login(payload.getEmail(), payload.getPassword());
                    if (session != null) {
                Integer previousUserId = session.getUserId();
                if (previousUserId != null && previousUserId.intValue() != user.getId()) {
                    sessionRegistry.remove(previousUserId, session);
                }
                session.setAuthenticatedUser(user.getId(), user.getFullName() + " <" + user.getEmail() + ">");
                sessionRegistry.register(user.getId(), session);
            }
            return Response.ok(MessageType.AUTH_LOGIN, request.getRequestId(), user);
        } catch (AuthService.AuthException ex) {
            return Response.error(
                    MessageType.AUTH_LOGIN,
                    request.getRequestId(),
                    ex.getErrorCode(),
                    ex.getMessage());
        }
    }
}
