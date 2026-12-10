package iwish.server.features.auth.application;

import iwish.common.auth.User;
import iwish.common.protocol.ErrorCode;
import iwish.server.features.auth.data.UserRepository;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Business rules for user registration, authentication, and sign-out.
 */
public final class AuthService {

    public static final String INVALID_CREDENTIALS_MESSAGE = "Invalid email or password.";
    private static final int MIN_PASSWORD_LENGTH = 8;
    private static final int MAX_NAME_LENGTH = 100;
    private static final int MAX_EMAIL_LENGTH = 255;
    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[a-z0-9._%+-]+@[a-z0-9.-]+\\.[a-z]{2,}$");

    private final UserRepository userRepository;
    private final PasswordHasher passwordHasher;

    public AuthService(UserRepository userRepository, PasswordHasher passwordHasher) {
        this.userRepository = Objects.requireNonNull(userRepository, "userRepository");
        this.passwordHasher = Objects.requireNonNull(passwordHasher, "passwordHasher");
    }

    /**
     * Registers a new user with a unique lower-cased email and a PBKDF2-hashed password.
     */
    public User register(String fullName, String email, String password) {
        String trimmedName = fullName == null ? "" : fullName.trim();
        if (trimmedName.isEmpty() || trimmedName.length() > MAX_NAME_LENGTH) {
            throw new AuthException(ErrorCode.VALIDATION_FAILED, "Full name is required (max 100 characters).");
        }

        String normalizedEmail = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
        if (normalizedEmail.isEmpty()
                || normalizedEmail.length() > MAX_EMAIL_LENGTH
                || !EMAIL_PATTERN.matcher(normalizedEmail).matches()) {
            throw new AuthException(ErrorCode.VALIDATION_FAILED, "Please enter a valid email address.");
        }

        if (password == null || password.length() < MIN_PASSWORD_LENGTH) {
            throw new AuthException(ErrorCode.VALIDATION_FAILED,
                    "Password must be at least " + MIN_PASSWORD_LENGTH + " characters.");
        }

        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new AuthException(ErrorCode.EMAIL_TAKEN, "An account with this email already exists.");
        }

        String hash = passwordHasher.hash(password);
        try {
            return userRepository.insert(trimmedName, normalizedEmail, hash);
        } catch (UserRepository.DuplicateEmailException ex) {
            throw new AuthException(ErrorCode.EMAIL_TAKEN, "An account with this email already exists.");
        }
    }

    /**
     * Authenticates a user by email and password, returning a single generic error for any failure.
     */
    public User login(String email, String password) {
        if (email == null || password == null) {
            throw new AuthException(ErrorCode.INVALID_CREDENTIALS, INVALID_CREDENTIALS_MESSAGE);
        }
        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        if (normalizedEmail.isEmpty() || password.isEmpty()) {
            throw new AuthException(ErrorCode.INVALID_CREDENTIALS, INVALID_CREDENTIALS_MESSAGE);
        }

        Optional<UserRepository.StoredUser> found = userRepository.findByEmail(normalizedEmail);
        if (found.isEmpty() || !passwordHasher.verify(password, found.get().passwordHash())) {
            throw new AuthException(ErrorCode.INVALID_CREDENTIALS, INVALID_CREDENTIALS_MESSAGE);
        }
        return found.get().user();
    }

    /**
     * Performs domain cleanup when an authenticated user signs out.
     */
    public void logout(int userId) {
        if (userId <= 0) {
            throw new AuthException(ErrorCode.NOT_AUTHENTICATED, "Authentication required.");
        }
    }

    /**
     * Domain exception carrying the protocol {@link ErrorCode} for auth failures.
     */
    public static final class AuthException extends RuntimeException {
        private final ErrorCode errorCode;

        public AuthException(ErrorCode errorCode, String message) {
            super(message);
            this.errorCode = Objects.requireNonNull(errorCode, "errorCode");
        }

        public ErrorCode getErrorCode() {
            return errorCode;
        }
    }
}
