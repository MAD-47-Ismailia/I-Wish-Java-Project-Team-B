package iwish.client.core.network;

import iwish.common.protocol.ErrorCode;
import java.util.List;
import java.util.Locale;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class UserMessages {

    private static final Logger LOGGER = Logger.getLogger(UserMessages.class.getName());

    public static final String GENERIC = "Something went wrong. Please try again.";
    public static final String SIGN_IN_FIRST = "Please sign in first.";

    private static final List<String> FORBIDDEN_TERMS = List.of(
            "server",
            "port",
            "host",
            "ip address",
            "socket",
            "timeout",
            "timed out",
            "offline",
            "not connected",
            "check that it is running",
            "disconnected",
            "exception"
    );

    private UserMessages() {
    }

    public static String fromThrowable(Throwable failure) {
        if (failure == null) {
            return GENERIC;
        }

        ServiceException serviceException = findServiceException(failure);
        if (serviceException == null) {
            LOGGER.log(Level.WARNING, "Unexpected client error", failure);
            return GENERIC;
        }

        if (serviceException.isConnectionError()) {
            LOGGER.log(Level.WARNING, "Connection failure: " + serviceException.getMessage(), failure);
            return GENERIC;
        }

        ErrorCode code = serviceException.getErrorCode();
        if (code == null || code == ErrorCode.SERVER_ERROR) {
            LOGGER.log(Level.WARNING, "Service failure: " + serviceException.getMessage(), failure);
            return GENERIC;
        }
        if (code == ErrorCode.NOT_AUTHENTICATED) {
            return SIGN_IN_FIRST;
        }

        String raw = serviceException.getMessage();
        if (isSafeForUser(raw)) {
            return raw;
        }

        LOGGER.log(Level.WARNING, "Sanitized technical error message for code " + code + ": " + raw, failure);
        return GENERIC;
    }

    public static boolean isSafeForUser(String text) {
        if (text == null || text.isBlank()) {
            return false;
        }
        String lower = text.toLowerCase(Locale.ROOT);
        for (String term : FORBIDDEN_TERMS) {
            if (lower.contains(term)) {
                return false;
            }
        }
        return true;
    }

    private static ServiceException findServiceException(Throwable failure) {
        Throwable current = failure;
        while (current != null) {
            if (current instanceof ServiceException se) {
                return se;
            }
            current = current.getCause();
        }
        return null;
    }
}
