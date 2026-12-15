package iwish.server.features.auth.application;

import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

public final class ServerAdminAuthService {

    public static final String ADMIN_ROLE = "ADMIN";
    public static final String MSG_INVALID = "Invalid credentials or not authorized.";

    private static final int MAX_ATTEMPTS = 5;
    private static final Duration LOCK_DURATION = Duration.ofSeconds(30);

    public record AdminAccount(String passwordHash, String role) {
    }

    public interface AccountLookup {
        Optional<AdminAccount> findByEmail(String normalizedEmail);
    }

    public interface PasswordVerifier {
        boolean matches(String rawPassword, String storedHash);
    }

    public static final class LockedException extends RuntimeException {
        private final long secondsLeft;

        public LockedException(long secondsLeft) {
            super("Too many attempts. Try again in " + secondsLeft + " seconds.");
            this.secondsLeft = secondsLeft;
        }

        public long secondsLeft() {
            return secondsLeft;
        }
    }

    private final AccountLookup lookup;
    private final PasswordVerifier verifier;
    private int failedAttempts;
    private Instant lockedUntil = Instant.EPOCH;

    public ServerAdminAuthService(AccountLookup lookup, PasswordVerifier verifier) {
        this.lookup = Objects.requireNonNull(lookup, "lookup");
        this.verifier = Objects.requireNonNull(verifier, "verifier");
    }

    /** True only for an existing ADMIN with the right password. Throws LockedException while locked. */
    public synchronized boolean authenticate(String email, String rawPassword) {
        Instant now = Instant.now();
        if (now.isBefore(lockedUntil)) {
            throw new LockedException(Duration.between(now, lockedUntil).toSeconds() + 1);
        }
        String normalized = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
        boolean ok = !normalized.isEmpty()
                && rawPassword != null
                && lookup.findByEmail(normalized)
                        .filter(a -> ADMIN_ROLE.equalsIgnoreCase(a.role()))
                        .map(a -> verifier.matches(rawPassword, a.passwordHash()))
                        .orElse(false);
        if (ok) {
            failedAttempts = 0;
            return true;
        }
        failedAttempts++;
        if (failedAttempts >= MAX_ATTEMPTS) {
            failedAttempts = 0;
            lockedUntil = Instant.now().plus(LOCK_DURATION);
        }
        return false;
    }
}