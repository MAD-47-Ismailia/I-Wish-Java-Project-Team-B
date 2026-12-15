package iwish.client.features.auth.application;

import iwish.client.core.SessionHolder;
import iwish.client.core.network.ServerTransport;
import iwish.client.core.network.ServiceException;
import iwish.client.core.network.UserMessages;
import iwish.common.auth.LoginRequest;
import iwish.common.auth.RegisterRequest;
import iwish.common.auth.UpdateProfileRequest;
import iwish.common.auth.User;
import iwish.common.protocol.ErrorCode;
import iwish.common.protocol.MessageType;
import iwish.common.protocol.Request;
import iwish.common.protocol.Response;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

public final class AuthService {

    public static final String MSG_EMAIL_TAKEN = "This email address is already registered.";
    public static final String MSG_INVALID_CREDENTIALS = "Wrong email or password.";
    public static final String MSG_SERVER_ERROR = UserMessages.GENERIC;

    private final ServerTransport connection;
    private final SessionHolder sessionHolder;

    public AuthService(ServerTransport connection, SessionHolder sessionHolder) {
        this.connection = Objects.requireNonNull(connection, "connection");
        this.sessionHolder = Objects.requireNonNull(sessionHolder, "sessionHolder");
    }

    public User register(String fullName, String email, String password) {
        return register(fullName, email, password, null, null);
    }

    public User register(String fullName,
                         String email,
                         String password,
                         byte[] avatar,
                         LocalDate birthDate) {
        String trimmedName = fullName == null ? "" : fullName.trim();
        String normalizedEmail = normalizeEmail(email);

        Response response = connection.send(Request.of(
                MessageType.AUTH_REGISTER,
                new RegisterRequest(trimmedName, normalizedEmail, password, avatar, birthDate)));

        if (!response.isSuccess()) {
            throw mapError(response);
        }
        if (!(response.getPayload() instanceof User user)) {
            throw new ServiceException(ErrorCode.SERVER_ERROR, MSG_SERVER_ERROR);
        }
        return user;
    }

    public User login(String email, String password) {
        String normalizedEmail = normalizeEmail(email);

        Response response = connection.send(Request.of(
                MessageType.AUTH_LOGIN,
                new LoginRequest(normalizedEmail, password)));

        if (!response.isSuccess()) {
            throw mapError(response);
        }
        if (!(response.getPayload() instanceof User user)) {
            throw new ServiceException(ErrorCode.SERVER_ERROR, MSG_SERVER_ERROR);
        }
        sessionHolder.setCurrentUser(user);
        return user;
    }

    public User getProfile() {
        Response response = connection.send(Request.of(MessageType.AUTH_PROFILE_GET));
        if (!response.isSuccess()) {
            throw mapError(response);
        }
        if (!(response.getPayload() instanceof User user)) {
            throw new ServiceException(ErrorCode.SERVER_ERROR, MSG_SERVER_ERROR);
        }
        sessionHolder.setCurrentUser(user);
        return user;
    }

    public User updateProfile(byte[] avatar, boolean removeAvatar, LocalDate birthDate) {
        Response response = connection.send(Request.of(
                MessageType.AUTH_PROFILE_UPDATE,
                new UpdateProfileRequest(avatar, removeAvatar, birthDate)));
        if (!response.isSuccess()) {
            throw mapError(response);
        }
        if (!(response.getPayload() instanceof User user)) {
            throw new ServiceException(ErrorCode.SERVER_ERROR, MSG_SERVER_ERROR);
        }
        sessionHolder.setCurrentUser(user);
        return user;
    }

    public void logout() {
        try {
            if (connection.isConnected() && sessionHolder.isLoggedIn()) {
                connection.send(Request.of(MessageType.AUTH_LOGOUT));
            }
        } finally {
            sessionHolder.clear();
        }
    }

    public Optional<User> currentUser() {
        return sessionHolder.getCurrentUser();
    }

    private static String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    private static ServiceException mapError(Response response) {
        ErrorCode code = response.getError();
        if (code == null) {
            return new ServiceException(ErrorCode.SERVER_ERROR, MSG_SERVER_ERROR);
        }
        return switch (code) {
            case EMAIL_TAKEN -> new ServiceException(code, MSG_EMAIL_TAKEN);
            case INVALID_CREDENTIALS -> new ServiceException(code, MSG_INVALID_CREDENTIALS);
            case VALIDATION_FAILED -> new ServiceException(
                    code,
                    UserMessages.isSafeForUser(response.getMessage()) ? response.getMessage() : "Please check your input and try again.");
            case NOT_AUTHENTICATED -> new ServiceException(code, "Please sign in first.");
            default -> new ServiceException(code, MSG_SERVER_ERROR);
        };
    }

    private static boolean hasText(String text) {
        return text != null && !text.isBlank();
    }
}
