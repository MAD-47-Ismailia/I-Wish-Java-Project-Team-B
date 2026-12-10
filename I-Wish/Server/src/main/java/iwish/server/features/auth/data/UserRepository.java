package iwish.server.features.auth.data;

import iwish.common.auth.User;
import iwish.server.core.db.Database;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Statement;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

/**
 * JDBC repository for the {@code USERS} table.
 */
public final class UserRepository {

    private static final String FIND_BY_ID_SQL =
            "SELECT user_id, full_name, email FROM users WHERE user_id = ? AND is_active = TRUE AND deleted_at IS NULL";
    private static final String FIND_BY_EMAIL_SQL =
            "SELECT user_id, full_name, email, password_hash FROM users "
            + "WHERE email = ? AND is_active = TRUE AND deleted_at IS NULL";
    private static final String EXISTS_BY_EMAIL_SQL =
            "SELECT 1 FROM users WHERE email = ? FETCH FIRST 1 ROWS ONLY";
    private static final String EXISTS_BY_USERNAME_SQL =
            "SELECT 1 FROM users WHERE username = ? FETCH FIRST 1 ROWS ONLY";
    private static final String INSERT_SQL =
            "INSERT INTO users (username, email, password_hash, full_name) VALUES (?, ?, ?, ?)";

    private final Database database;

    public UserRepository(Database database) {
        this.database = Objects.requireNonNull(database, "database");
    }

    /**
     * Finds an active user by ID.
     */
    public Optional<User> findById(int id) {
        try (Connection conn = database.getConnection();
             PreparedStatement ps = conn.prepareStatement(FIND_BY_ID_SQL)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                return Optional.of(new User(
                        rs.getInt("user_id"),
                        rs.getString("full_name"),
                        rs.getString("email")));
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to find user by id " + id, ex);
        }
    }

    /**
     * Finds an active user and stored password hash by lower-cased email.
     */
    public Optional<StoredUser> findByEmail(String email) {
        String normalized = normalizeEmail(email);
        try (Connection conn = database.getConnection();
             PreparedStatement ps = conn.prepareStatement(FIND_BY_EMAIL_SQL)) {
            ps.setString(1, normalized);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                User user = new User(
                        rs.getInt("user_id"),
                        rs.getString("full_name"),
                        rs.getString("email"));
                return Optional.of(new StoredUser(user, rs.getString("password_hash")));
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to find user by email", ex);
        }
    }

    /**
     * Checks whether any account already uses the given lower-cased email.
     */
    public boolean existsByEmail(String email) {
        String normalized = normalizeEmail(email);
        try (Connection conn = database.getConnection();
             PreparedStatement ps = conn.prepareStatement(EXISTS_BY_EMAIL_SQL)) {
            ps.setString(1, normalized);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to check email existence", ex);
        }
    }

    /**
     * Inserts a new user with a lower-cased email and generated unique username.
     */
    public User insert(String fullName, String email, String passwordHash) {
        Objects.requireNonNull(fullName, "fullName");
        Objects.requireNonNull(passwordHash, "passwordHash");
        String normalizedEmail = normalizeEmail(email);
        String trimmedName = fullName.trim();

        try (Connection conn = database.getConnection()) {
            String username = resolveUniqueUsername(conn, normalizedEmail);
            try (PreparedStatement ps = conn.prepareStatement(INSERT_SQL, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, username);
                ps.setString(2, normalizedEmail);
                ps.setString(3, passwordHash);
                ps.setString(4, trimmedName);
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (!keys.next()) {
                        throw new IllegalStateException("No user_id returned on user insert");
                    }
                    return new User(keys.getInt(1), trimmedName, normalizedEmail);
                }
            }
        } catch (SQLIntegrityConstraintViolationException ex) {
            throw new DuplicateEmailException("Email already exists", ex);
        } catch (SQLException ex) {
            if ("23505".equals(ex.getSQLState())) {
                throw new DuplicateEmailException("Email already exists", ex);
            }
            throw new IllegalStateException("Failed to insert user", ex);
        }
    }

    private static String normalizeEmail(String email) {
        Objects.requireNonNull(email, "email");
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private static String resolveUniqueUsername(Connection conn, String normalizedEmail) throws SQLException {
        int atIndex = normalizedEmail.indexOf('@');
        String base = atIndex > 0 ? normalizedEmail.substring(0, atIndex) : normalizedEmail;
        base = base.replaceAll("[^a-z0-9_]", "_");
        if (base.isEmpty()) {
            base = "user";
        }
        if (base.length() > 36) {
            base = base.substring(0, 36);
        }
        String candidate = base;
        int suffix = 2;
        while (usernameExists(conn, candidate)) {
            candidate = base + "_" + suffix++;
        }
        return candidate;
    }

    private static boolean usernameExists(Connection conn, String username) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(EXISTS_BY_USERNAME_SQL)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /**
     * Server-internal projection pairing a public {@link User} with its stored password hash.
     */
    public record StoredUser(User user, String passwordHash) {
    }

    /**
     * Raised when inserting a user violates the unique email constraint.
     */
    public static final class DuplicateEmailException extends RuntimeException {
        public DuplicateEmailException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
