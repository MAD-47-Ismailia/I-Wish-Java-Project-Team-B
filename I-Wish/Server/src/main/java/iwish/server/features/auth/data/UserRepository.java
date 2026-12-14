package iwish.server.features.auth.data;

import iwish.common.auth.User;
import iwish.server.core.db.TransactionRunner;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

public final class UserRepository {
    private static final String FIND_BY_ID_SQL =
            "SELECT user_id, full_name, email, avatar, birth_date FROM users "
            + "WHERE user_id = ? AND is_active = TRUE AND deleted_at IS NULL";
    private static final String FIND_BY_EMAIL_SQL =
            "SELECT user_id, full_name, email, password_hash, role, avatar, birth_date FROM users "
            + "WHERE email = ? AND is_active = TRUE AND deleted_at IS NULL";
    private static final String EXISTS_BY_EMAIL_SQL =
            "SELECT 1 FROM users WHERE email = ? FETCH FIRST 1 ROWS ONLY";
    private static final String EXISTS_BY_USERNAME_SQL =
            "SELECT 1 FROM users WHERE username = ? FETCH FIRST 1 ROWS ONLY";
    private static final String INSERT_SQL =
            "INSERT INTO users (username, email, password_hash, full_name, avatar, birth_date) VALUES (?, ?, ?, ?, ?, ?)";
    private static final String UPDATE_AVATAR_SQL =
            "UPDATE users SET avatar = ?, updated_at = CURRENT_TIMESTAMP "
            + "WHERE user_id = ? AND is_active = TRUE AND deleted_at IS NULL";
    private static final String UPDATE_BIRTH_DATE_SQL =
            "UPDATE users SET birth_date = ?, updated_at = CURRENT_TIMESTAMP "
            + "WHERE user_id = ? AND is_active = TRUE AND deleted_at IS NULL";
    private static final String UPDATE_BOTH_SQL =
            "UPDATE users SET avatar = ?, birth_date = ?, updated_at = CURRENT_TIMESTAMP "
            + "WHERE user_id = ? AND is_active = TRUE AND deleted_at IS NULL";
    private static final String INSERT_ADMIN_SQL =
            "INSERT INTO users (username, email, password_hash, full_name, role) VALUES (?, ?, ?, ?, 'ADMIN')";
    private static final String UPDATE_PASSWORD_SQL =
            "UPDATE users SET password_hash = ?, updated_at = CURRENT_TIMESTAMP "
            + "WHERE email = ? AND is_active = TRUE AND deleted_at IS NULL";

    private final TransactionRunner transactionRunner;

    public UserRepository(TransactionRunner transactionRunner) {
        this.transactionRunner = Objects.requireNonNull(transactionRunner, "transactionRunner");
    }

    public Optional<User> findById(int id) {
        return transactionRunner.withConnection(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(FIND_BY_ID_SQL)) {
                ps.setInt(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        return Optional.empty();
                    }
                    return Optional.of(mapUser(rs));
                }
            }
        });
    }

    public Optional<StoredUser> findByEmail(String email) {
        String normalized = normalizeEmail(email);
        return transactionRunner.withConnection(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(FIND_BY_EMAIL_SQL)) {
                ps.setString(1, normalized);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        return Optional.empty();
                    }
                    return Optional.of(new StoredUser(
                            mapUser(rs), rs.getString("password_hash"), rs.getString("role")));
                }
            }
        });
    }

    public boolean existsByEmail(String email) {
        String normalized = normalizeEmail(email);
        return transactionRunner.withConnection(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(EXISTS_BY_EMAIL_SQL)) {
                ps.setString(1, normalized);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next();
                }
            }
        });
    }

    public User insert(String fullName, String email, String passwordHash) {
        return insert(fullName, email, passwordHash, null, null);
    }

    public User insert(String fullName,
                       String email,
                       String passwordHash,
                       byte[] avatar,
                       LocalDate birthDate) {
        Objects.requireNonNull(fullName, "fullName");
        Objects.requireNonNull(passwordHash, "passwordHash");
        String normalizedEmail = normalizeEmail(email);
        String trimmedName = fullName.trim();
        byte[] avatarCopy = avatar == null ? null : Arrays.copyOf(avatar, avatar.length);

        return transactionRunner.withConnection(conn -> {
            String username = resolveUniqueUsername(conn, normalizedEmail);
            try (PreparedStatement ps = conn.prepareStatement(INSERT_SQL, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, username);
                ps.setString(2, normalizedEmail);
                ps.setString(3, passwordHash);
                ps.setString(4, trimmedName);
                setAvatarParam(ps, 5, avatarCopy);
                setBirthDateParam(ps, 6, birthDate);
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (!keys.next()) {
                        throw new IllegalStateException("No user_id returned on user insert");
                    }
                    return new User(keys.getInt(1), trimmedName, normalizedEmail, avatarCopy, birthDate);
                }
            } catch (SQLIntegrityConstraintViolationException ex) {
                throw new DuplicateEmailException("Email already exists", ex);
            } catch (SQLException ex) {
                if ("23505".equals(ex.getSQLState())) {
                    throw new DuplicateEmailException("Email already exists", ex);
                }
                throw ex;
            }
        });
    }

    public Optional<User> update(int userId, byte[] avatar, boolean updateAvatar, LocalDate birthDate) {
        if (!updateAvatar && birthDate == null) {
            return findById(userId);
        }
        byte[] avatarCopy = avatar == null ? null : Arrays.copyOf(avatar, avatar.length);
        return transactionRunner.withConnection(conn -> {
            int updated;
            if (updateAvatar && birthDate != null) {
                try (PreparedStatement ps = conn.prepareStatement(UPDATE_BOTH_SQL)) {
                    setAvatarParam(ps, 1, avatarCopy);
                    setBirthDateParam(ps, 2, birthDate);
                    ps.setInt(3, userId);
                    updated = ps.executeUpdate();
                }
            } else if (updateAvatar) {
                try (PreparedStatement ps = conn.prepareStatement(UPDATE_AVATAR_SQL)) {
                    setAvatarParam(ps, 1, avatarCopy);
                    ps.setInt(2, userId);
                    updated = ps.executeUpdate();
                }
            } else {
                try (PreparedStatement ps = conn.prepareStatement(UPDATE_BIRTH_DATE_SQL)) {
                    setBirthDateParam(ps, 1, birthDate);
                    ps.setInt(2, userId);
                    updated = ps.executeUpdate();
                }
            }
            if (updated == 0) {
                return Optional.empty();
            }
            try (PreparedStatement ps = conn.prepareStatement(FIND_BY_ID_SQL)) {
                ps.setInt(1, userId);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? Optional.of(mapUser(rs)) : Optional.empty();
                }
            }
        });
    }

    public void insertAdmin(String fullName, String email, String passwordHash) {
        Objects.requireNonNull(fullName, "fullName");
        Objects.requireNonNull(passwordHash, "passwordHash");
        String normalizedEmail = normalizeEmail(email);
        String trimmedName = fullName.trim();
        transactionRunner.withConnectionVoid(conn -> {
            String username = resolveUniqueUsername(conn, normalizedEmail);
            try (PreparedStatement ps = conn.prepareStatement(INSERT_ADMIN_SQL)) {
                ps.setString(1, username);
                ps.setString(2, normalizedEmail);
                ps.setString(3, passwordHash);
                ps.setString(4, trimmedName);
                ps.executeUpdate();
            }
        });
    }

    public void updatePasswordHash(String email, String passwordHash) {
        Objects.requireNonNull(passwordHash, "passwordHash");
        String normalizedEmail = normalizeEmail(email);
        transactionRunner.withConnectionVoid(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(UPDATE_PASSWORD_SQL)) {
                ps.setString(1, passwordHash);
                ps.setString(2, normalizedEmail);
                ps.executeUpdate();
            }
        });
    }

    private static User mapUser(ResultSet rs) throws SQLException {
        byte[] avatar = rs.getBytes("avatar");
        Date sqlDate = rs.getDate("birth_date");
        LocalDate birthDate = sqlDate == null ? null : sqlDate.toLocalDate();
        return new User(
                rs.getInt("user_id"),
                rs.getString("full_name"),
                rs.getString("email"),
                avatar,
                birthDate);
    }

    private static void setAvatarParam(PreparedStatement ps, int index, byte[] avatar) throws SQLException {
        if (avatar == null || avatar.length == 0) {
            ps.setNull(index, Types.BLOB);
        } else {
            ps.setBytes(index, avatar);
        }
    }

    private static void setBirthDateParam(PreparedStatement ps, int index, LocalDate birthDate) throws SQLException {
        if (birthDate == null) {
            ps.setNull(index, Types.DATE);
        } else {
            ps.setDate(index, Date.valueOf(birthDate));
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

    public record StoredUser(User user, String passwordHash, String role) {
        public boolean isAdmin() {
            return "ADMIN".equalsIgnoreCase(role);
        }
    }

    public static final class DuplicateEmailException extends RuntimeException {
        public DuplicateEmailException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}