package iwish.client.features.auth.application;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.DecimalStyle;
import java.time.format.ResolverStyle;
import java.util.Locale;
import java.util.regex.Pattern;

public final class BirthDateValidator {

    public record Result(LocalDate date, String errorMessage) {
        public boolean isValid() {
            return errorMessage == null;
        }
    }

    public static final String PATTERN = "yyyy-MM-dd";
    public static final int MIN_AGE_YEARS = 13;
    public static final int MAX_AGE_YEARS = 120;

    public static final String MSG_FORMAT = "Enter the date as yyyy-mm-dd, for example 2003-02-26.";
    public static final String MSG_FUTURE = "The birth date cannot be in the future.";
    public static final String MSG_UNDER_AGE = "You must be 13 or older to join.";
    public static final String MSG_TOO_OLD = "Please check the year of your birth date.";

    public static final DateTimeFormatter STRICT_FORMATTER = DateTimeFormatter
            .ofPattern("uuuu-MM-dd", Locale.ROOT)
            .withDecimalStyle(DecimalStyle.STANDARD)
            .withResolverStyle(ResolverStyle.STRICT);

    private static final Pattern IN_PROGRESS_PATTERN =
            Pattern.compile("^[0-9]{0,4}(-[0-9]{0,2}(-[0-9]{0,2})?)?$");

    private BirthDateValidator() {
    }

    public static String format(LocalDate date) {
        return date == null ? "" : STRICT_FORMATTER.format(date);
    }

    public static LocalDate parseStrict(String rawText) {
        if (rawText == null || rawText.trim().isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(rawText.trim(), STRICT_FORMATTER);
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException(MSG_FORMAT, ex);
        }
    }

    public static String validateDate(LocalDate date) {
        return validateDate(date, LocalDate.now());
    }

    public static String validateDate(LocalDate date, LocalDate today) {
        if (date == null) {
            return null;
        }
        LocalDate effectiveToday = today == null ? LocalDate.now() : today;
        if (date.isAfter(effectiveToday)) {
            return MSG_FUTURE;
        }
        if (date.isAfter(effectiveToday.minusYears(MIN_AGE_YEARS))) {
            return MSG_UNDER_AGE;
        }
        if (date.isBefore(effectiveToday.minusYears(MAX_AGE_YEARS))) {
            return MSG_TOO_OLD;
        }
        return null;
    }

    public static Result parseAndValidate(String rawText) {
        return parseAndValidate(rawText, LocalDate.now());
    }

    public static Result parseAndValidate(String rawText, LocalDate today) {
        if (rawText == null || rawText.trim().isEmpty()) {
            return new Result(null, null);
        }
        LocalDate parsed;
        try {
            parsed = parseStrict(rawText);
        } catch (IllegalArgumentException ex) {
            return new Result(null, MSG_FORMAT);
        }
        String rangeError = validateDate(parsed, today);
        return new Result(parsed, rangeError);
    }

    public static boolean isPotentiallyInProgress(String rawText) {
        if (rawText == null) {
            return true;
        }
        String trimmed = rawText.trim();
        return trimmed.length() < 10 && IN_PROGRESS_PATTERN.matcher(trimmed).matches();
    }
}
