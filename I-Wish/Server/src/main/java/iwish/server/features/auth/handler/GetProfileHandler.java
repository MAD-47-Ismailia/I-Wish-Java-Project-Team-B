package iwish.server.features.auth.handler;

import iwish.common.auth.User;
import iwish.common.protocol.ErrorCode;
import iwish.common.protocol.MessageType;
import iwish.common.protocol.Request;
import iwish.common.protocol.Response;
import iwish.server.core.net.ClientHandler;
import iwish.server.core.net.RequestHandler;
import iwish.server.features.auth.application.AuthService;
import java.util.Objects;

public final class GetProfileHandler implements RequestHandler {

    private final AuthService authService;

    public GetProfileHandler(AuthService authService) {
        this.authService = Objects.requireNonNull(authService, "authService");
    }

    @Override
    public Response handle(Request request, ClientHandler session) {
        Integer userId = session == null ? null : session.getUserId();
        if (userId == null) {
            return Response.error(
                    MessageType.AUTH_PROFILE_GET,
                    request.getRequestId(),
                    ErrorCode.NOT_AUTHENTICATED,
                    "Authentication required.");
        }
        try {
            User user = authService.getProfile(userId);
            session.setAuthenticatedUser(user.getId(), user.getFullName() + " <" + user.getEmail() + ">");
            return Response.ok(MessageType.AUTH_PROFILE_GET, request.getRequestId(), user);
        } catch (AuthService.AuthException ex) {
            return Response.error(
                    MessageType.AUTH_PROFILE_GET,
                    request.getRequestId(),
                    ex.getErrorCode(),
                    ex.getMessage());
        }
    }
}
