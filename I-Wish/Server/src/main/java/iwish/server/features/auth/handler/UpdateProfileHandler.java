package iwish.server.features.auth.handler;

import iwish.common.auth.UpdateProfileRequest;
import iwish.common.auth.User;
import iwish.common.protocol.ErrorCode;
import iwish.common.protocol.MessageType;
import iwish.common.protocol.Request;
import iwish.common.protocol.Response;
import iwish.server.core.net.ClientHandler;
import iwish.server.core.net.RequestHandler;
import iwish.server.features.auth.application.AuthService;
import java.util.Objects;

public final class UpdateProfileHandler implements RequestHandler {

    private final AuthService authService;

    public UpdateProfileHandler(AuthService authService) {
        this.authService = Objects.requireNonNull(authService, "authService");
    }

    @Override
    public Response handle(Request request, ClientHandler session) {
        Integer userId = session == null ? null : session.getUserId();
        if (userId == null) {
            return Response.error(
                    MessageType.AUTH_PROFILE_UPDATE,
                    request.getRequestId(),
                    ErrorCode.NOT_AUTHENTICATED,
                    "Authentication required.");
        }
        UpdateProfileRequest payload = null;
        if (request.getPayload() != null) {
            if (!(request.getPayload() instanceof UpdateProfileRequest req)) {
                return Response.error(
                        MessageType.AUTH_PROFILE_UPDATE,
                        request.getRequestId(),
                        ErrorCode.VALIDATION_FAILED,
                        "Expected UpdateProfileRequest payload.");
            }
            payload = req;
        }
        try {
            User updated = authService.updateProfile(userId, payload);
            session.setAuthenticatedUser(updated.getId(), updated.getFullName() + " <" + updated.getEmail() + ">");
            return Response.ok(MessageType.AUTH_PROFILE_UPDATE, request.getRequestId(), updated);
        } catch (AuthService.AuthException ex) {
            return Response.error(
                    MessageType.AUTH_PROFILE_UPDATE,
                    request.getRequestId(),
                    ex.getErrorCode(),
                    ex.getMessage());
        }
    }
}
