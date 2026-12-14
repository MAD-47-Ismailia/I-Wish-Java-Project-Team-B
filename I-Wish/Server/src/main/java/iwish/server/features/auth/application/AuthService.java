package iwish.server.features.auth.application;

import iwish.common.auth.AvatarRules;
import iwish.common.auth.UpdateProfileRequest;
import iwish.common.auth.User;
import iwish.common.protocol.ErrorCode;
import iwish.server.core.db.TransactionRunner;
import iwish.server.features.auth.data.UserRepository;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;
import javax.imageio.ImageIO;

public final class AuthService {
    public static final String INVALID_CREDENTIALS_MESSAGE = "Invalid email or password.";
    public static final String BIRTH_DATE_LOCKED_MESSAGE = "Birth date is already set and cannot be changed";

    private static final int MIN_PASSWORD_LENGTH = 8;
    private static final int MAX_NAME_LENGTH = 100;
    private static final int MAX_EMAIL_LENGTH = 255;
    private static final LocalDate MIN_BIRTH_DATE = LocalDate.of(1900, 1, 1);
    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[a-z0-9._%+-]+@[a-z0-9.-]+\\.[a-z]{2,}$");

    private final UserRepository userRepository;
    private final PasswordHasher passwordHasher;
    private final TransactionRunner transactionRunner;

    public AuthService(UserRepository userRepository, PasswordHasher passwordHasher) {
        this(userRepository, passwordHasher, null);
    }

    public AuthService(UserRepository userRepository,
                       PasswordHasher passwordHasher,
                       TransactionRunner transactionRunner) {
        this.userRepository = Objects.requireNonNull(userRepository, "userRepository");
        this.passwordHasher = Objects.requireNonNull(passwordHasher, "passwordHasher");
        this.transactionRunner = transactionRunner;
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

        if (avatar != null) {
            validateAvatarBytes(avatar);
        }
        if (birthDate != null) {
            validateBirthDate(birthDate);
        }

        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new AuthException(ErrorCode.EMAIL_TAKEN, "An account with this email already exists.");
        }

        String hash = passwordHasher.hash(password);
        try {
            return userRepository.insert(trimmedName, normalizedEmail, hash, avatar, birthDate);
        } catch (UserRepository.DuplicateEmailException ex) {
            throw new AuthException(ErrorCode.EMAIL_TAKEN, "An account with this email already exists.");
        }
    }

    public User login(String email, String password) {
        if (email == null || password == null) {
            throw new AuthException(ErrorCode.INVALID_CREDENTIALS, INVALID_CREDENTIALS_MESSAGE);
        }
        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        if (normalizedEmail.isEmpty() || password.isEmpty()) {
            throw new AuthException(ErrorCode.INVALID_CREDENTIALS, INVALID_CREDENTIALS_MESSAGE);
        }

        Optional<UserRepository.StoredUser> found = userRepository.findByEmail(normalizedEmail);
            if (found.isEmpty()
                || !passwordHasher.verify(password, found.get().passwordHash())
                || found.get().isAdmin()) {
            throw new AuthException(ErrorCode.INVALID_CREDENTIALS, INVALID_CREDENTIALS_MESSAGE);
        }
        return found.get().user();
    }

    public User getProfile(int userId) {
        if (userId <= 0) {
            throw new AuthException(ErrorCode.NOT_AUTHENTICATED, "Authentication required.");
        }
        return userRepository.findById(userId)
                .orElseThrow(() -> new AuthException(ErrorCode.NOT_FOUND, "Account not found."));
    }

    public User updateProfile(int userId, UpdateProfileRequest request) {
        if (userId <= 0) {
            throw new AuthException(ErrorCode.NOT_AUTHENTICATED, "Authentication required.");
        }
        if (request == null) {
            return getProfile(userId);
        }
        byte[] newAvatar = request.getAvatar();
        boolean removeAvatar = request.isRemoveAvatar();
        LocalDate newBirthDate = request.getBirthDate();

        if (newAvatar == null && !removeAvatar && newBirthDate == null) {
            return getProfile(userId);
        }
        if (newAvatar != null) {
            validateAvatarBytes(newAvatar);
        }
        if (newBirthDate != null) {
            validateBirthDate(newBirthDate);
        }

        if (transactionRunner != null) {
            return transactionRunner.inTransaction(() -> applyProfileUpdate(userId, newAvatar, removeAvatar, newBirthDate));
        }
        return applyProfileUpdate(userId, newAvatar, removeAvatar, newBirthDate);
    }

    private User applyProfileUpdate(int userId, byte[] newAvatar, boolean removeAvatar, LocalDate newBirthDate) {
        User current = getProfile(userId);
        if (newBirthDate != null && current.getBirthDate() != null) {
            throw new AuthException(ErrorCode.VALIDATION_FAILED, BIRTH_DATE_LOCKED_MESSAGE);
        }
        boolean updateAvatar = newAvatar != null || removeAvatar;
        byte[] avatarToSave = removeAvatar ? null : newAvatar;
        return userRepository.update(userId, avatarToSave, updateAvatar, newBirthDate)
                .orElseThrow(() -> new AuthException(ErrorCode.NOT_FOUND, "Account not found."));
    }

    public void logout(int userId) {
        if (userId <= 0) {
            throw new AuthException(ErrorCode.NOT_AUTHENTICATED, "Authentication required.");
        }
    }

    private static void validateBirthDate(LocalDate birthDate) {
        LocalDate today = LocalDate.now();
        if (birthDate.isAfter(today)) {
            throw new AuthException(ErrorCode.VALIDATION_FAILED, "Birth date cannot be in the future.");
        }
        if (birthDate.isBefore(MIN_BIRTH_DATE)) {
            throw new AuthException(ErrorCode.VALIDATION_FAILED, "Birth date cannot be earlier than 1900-01-01.");
        }
    }

    private static void validateAvatarBytes(byte[] avatar) {
        if (avatar.length == 0 || avatar.length > AvatarRules.MAX_BYTES) {
            throw new AuthException(ErrorCode.VALIDATION_FAILED,
                    "Profile picture must be " + (AvatarRules.MAX_BYTES / 1024) + " KB or smaller.");
        }
        if (!hasPngOrJpegMagicBytes(avatar)) {
            throw new AuthException(ErrorCode.VALIDATION_FAILED, "Profile picture must be a PNG or JPG image.");
        }
        try {
            BufferedImage image = ImageIO.read(new ByteArrayInputStream(avatar));
            if (image == null || image.getWidth() <= 0 || image.getHeight() <= 0) {
                throw new AuthException(ErrorCode.VALIDATION_FAILED, "Profile picture must be a valid PNG or JPG image.");
            }
            if (image.getWidth() > AvatarRules.MAX_DIMENSION || image.getHeight() > AvatarRules.MAX_DIMENSION) {
                throw new AuthException(ErrorCode.VALIDATION_FAILED,
                        "Profile picture dimensions must be at most "
                        + AvatarRules.MAX_DIMENSION + "x" + AvatarRules.MAX_DIMENSION + " pixels.");
            }
        } catch (IOException ex) {
            throw new AuthException(ErrorCode.VALIDATION_FAILED, "Profile picture could not be decoded.");
        }
    }

    private static boolean hasPngOrJpegMagicBytes(byte[] bytes) {
        boolean isPng = bytes.length >= 8
                && (bytes[0] & 0xFF) == 0x89
                && bytes[1] == 'P'
                && bytes[2] == 'N'
                && bytes[3] == 'G'
                && bytes[4] == 0x0D
                && bytes[5] == 0x0A
                && bytes[6] == 0x1A
                && bytes[7] == 0x0A;
        boolean isJpeg = bytes.length >= 3
                && (bytes[0] & 0xFF) == 0xFF
                && (bytes[1] & 0xFF) == 0xD8
                && (bytes[2] & 0xFF) == 0xFF;
        return isPng || isJpeg;
    }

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
