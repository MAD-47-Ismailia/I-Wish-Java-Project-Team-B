package iwish.client.features.auth.application;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;
import javax.imageio.ImageIO;


public final class AuthValidator {

    public static final int NAME_MIN_LENGTH = 2;
    public static final int NAME_MAX_LENGTH = 100;
    public static final int EMAIL_MAX_LENGTH = 255;
    public static final int PASSWORD_MIN_LENGTH = 8;
    public static final int PASSWORD_MAX_LENGTH = 128;
    public static final int MIN_AGE_YEARS = 13;
    public static final int MAX_AGE_YEARS = 120;
    public static final long MAX_AVATAR_BYTES = 2L * 1024 * 1024;
    public static final int MIN_AVATAR_DIMENSION = 64;

    public static final String MSG_FULL_NAME = "Enter your full name (2 to 100 letters).";
    public static final String MSG_EMAIL = "Enter a valid email address.";
    public static final String MSG_PASSWORD_REGISTER = "Use 8 or more characters with a letter and a number.";
    public static final String MSG_PASSWORD_LOGIN = "Enter your password.";
    public static final String MSG_CONFIRM_PASSWORD = "Passwords do not match.";
    public static final String MSG_BIRTH_DATE = "Enter a valid birth date (you must be 13 or older).";
    public static final String MSG_AVATAR = "Choose a PNG or JPG image under 2 MB.";

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final Pattern FULL_NAME_ALLOWED =
            Pattern.compile("^[\\p{IsLatin}\\p{IsArabic} '\\-.]+$");
    private static final Pattern FULL_NAME_HAS_LETTER =
            Pattern.compile(".*[\\p{IsLatin}\\p{IsArabic}].*");
    private static final Set<String> ALLOWED_IMAGE_EXTENSIONS = Set.of("png", "jpg", "jpeg");

    public String validateFullName(String fullName) {
        if (fullName == null) {
            return MSG_FULL_NAME;
        }
        String trimmed = fullName.trim();
        if (trimmed.length() < NAME_MIN_LENGTH || trimmed.length() > NAME_MAX_LENGTH) {
            return MSG_FULL_NAME;
        }
        if (!FULL_NAME_ALLOWED.matcher(trimmed).matches()
                || !FULL_NAME_HAS_LETTER.matcher(trimmed).matches()) {
            return MSG_FULL_NAME;
        }
        return null;
    }

    public String validateEmail(String email) {
        if (email == null) {
            return MSG_EMAIL;
        }
        String normalized = normalizeEmail(email);
        if (normalized.isEmpty()
                || normalized.length() > EMAIL_MAX_LENGTH
                || !EMAIL_PATTERN.matcher(normalized).matches()) {
            return MSG_EMAIL;
        }
        return null;
    }

    public String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    public String validateRegistrationPassword(String password) {
        if (password == null
                || password.length() < PASSWORD_MIN_LENGTH
                || password.length() > PASSWORD_MAX_LENGTH) {
            return MSG_PASSWORD_REGISTER;
        }
        boolean hasLetter = false;
        boolean hasDigit = false;
        for (int i = 0; i < password.length(); i++) {
            char ch = password.charAt(i);
            if (Character.isLetter(ch)) {
                hasLetter = true;
            } else if (Character.isDigit(ch)) {
                hasDigit = true;
            }
            if (hasLetter && hasDigit) {
                return null;
            }
        }
        return MSG_PASSWORD_REGISTER;
    }

    public String validateConfirmPassword(String password, String confirmPassword) {
        if (password == null || confirmPassword == null || !password.equals(confirmPassword)) {
            return MSG_CONFIRM_PASSWORD;
        }
        return null;
    }

    public String validateBirthDate(LocalDate birthDate) {
        return validateBirthDate(birthDate, LocalDate.now());
    }

    public String validateOptionalBirthDate(LocalDate birthDate) {
        return validateOptionalBirthDate(birthDate, LocalDate.now());
    }

    public String validateOptionalBirthDate(LocalDate birthDate, LocalDate today) {
        if (birthDate == null) {
            return null;
        }
        LocalDate effectiveToday = today == null ? LocalDate.now() : today;
        if (birthDate.isAfter(effectiveToday)) {
            return "Birth date cannot be in the future.";
        }
        if (birthDate.isBefore(LocalDate.of(1900, 1, 1))) {
            return "Birth date cannot be earlier than 1900-01-01.";
        }
        return null;
    }

    public String validateBirthDate(LocalDate birthDate, LocalDate today) {
        if (birthDate == null || today == null) {
            return MSG_BIRTH_DATE;
        }
        if (birthDate.isAfter(today)) {
            return MSG_BIRTH_DATE;
        }
        if (birthDate.isAfter(today.minusYears(MIN_AGE_YEARS))) {
            return MSG_BIRTH_DATE;
        }
        if (birthDate.isBefore(today.minusYears(MAX_AGE_YEARS))) {
            return MSG_BIRTH_DATE;
        }
        return null;
    }

    public String validateAvatar(File file) {
        return file == null ? null : validateAvatar(file.toPath());
    }

    public String validateAvatar(Path path) {
        if (path == null) {
            return null;
        }
        String fileName = path.getFileName() == null ? "" : path.getFileName().toString();
        int dot = fileName.lastIndexOf('.');
        if (dot < 0 || dot == fileName.length() - 1) {
            return MSG_AVATAR;
        }
        String ext = fileName.substring(dot + 1).toLowerCase(Locale.ROOT);
        if (!ALLOWED_IMAGE_EXTENSIONS.contains(ext)) {
            return MSG_AVATAR;
        }
        try {
            if (!Files.isRegularFile(path)) {
                return MSG_AVATAR;
            }
            long size = Files.size(path);
            if (size <= 0 || size > MAX_AVATAR_BYTES) {
                return MSG_AVATAR;
            }
            BufferedImage image = ImageIO.read(path.toFile());
            if (image == null
                    || image.getWidth() < MIN_AVATAR_DIMENSION
                    || image.getHeight() < MIN_AVATAR_DIMENSION) {
                return MSG_AVATAR;
            }
            return null;
        } catch (IOException ex) {
            return MSG_AVATAR;
        }
    }

    public String validateLoginEmail(String email) {
        return validateEmail(email);
    }

    public String validateLoginPassword(String password) {
        if (password == null || password.isEmpty()) {
            return MSG_PASSWORD_LOGIN;
        }
        return null;
    }
}
