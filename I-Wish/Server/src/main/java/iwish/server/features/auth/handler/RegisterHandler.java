package iwish.server.features.auth.handler;

import iwish.common.auth.RegisterRequest;
import iwish.common.auth.User;
import iwish.common.protocol.ErrorCode;
import iwish.common.protocol.MessageType;
import iwish.common.protocol.Request;
import iwish.common.protocol.Response;
import iwish.server.core.net.ClientHandler;
import iwish.server.core.net.RequestHandler;
import iwish.server.features.auth.application.AuthService;
import java.util.Objects;

public final class RegisterHandler implements RequestHandler {
    private final AuthService authService;

    public RegisterHandler(AuthService authService) {
        this.authService = Objects.requireNonNull(authService, "authService");
    }

    @Override
    public Response handle(Request request, ClientHandler session) {
        if (!(request.getPayload() instanceof RegisterRequest payload)) {
            return Response.error(
                    MessageType.AUTH_REGISTER,
                    request.getRequestId(),
                    ErrorCode.VALIDATION_FAILED,
                    "Expected RegisterRequest payload.");
        }
        try {
            User user = authService.register(
                    payload.getFullName(),
                    payload.getEmail(),
                    payload.getPassword(),
                    payload.getAvatar(),
                    payload.getBirthDate());
            return Response.ok(MessageType.AUTH_REGISTER, request.getRequestId(), user);
        } catch (AuthService.AuthException ex) {
            return Response.error(
                    MessageType.AUTH_REGISTER,
                    request.getRequestId(),
                    ex.getErrorCode(),
                    ex.getMessage());
        }
    }
}
