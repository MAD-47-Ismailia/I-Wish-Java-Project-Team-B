package iwish.server.features.notification.data;

import iwish.server.features.notification.domain.NotificationRepository;
import iwish.server.features.notification.domain.NotificationRow;
import iwish.server.features.notification.domain.NotificationStorageException;
import iwish.server.features.notification.domain.NotificationType;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public class JdbcNotificationRepository implements NotificationRepository {
    private final Supplier<Connection> connections;

    public JdbcNotificationRepository(Supplier<Connection> connections) {
        this.connections = connections;
    }

    @Override
    public long insert(int recipientId, NotificationType type,
                       Integer friendshipId, Integer completionId, String message) {
        String sql = "INSERT INTO NOTIFICATIONS (RECIPIENT_ID, TYPE, FRIENDSHIP_ID, COMPLETION_ID, MESSAGE) "
                   + "VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = connections.get().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, recipientId);
            ps.setString(2, type.name());
            if (friendshipId == null) ps.setNull(3, Types.INTEGER); else ps.setInt(3, friendshipId);
            if (completionId == null) ps.setNull(4, Types.INTEGER); else ps.setInt(4, completionId);
            ps.setString(5, message);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) return keys.getLong(1);
                throw new NotificationStorageException("No NOTIFICATION_ID returned", null);
            }
        } catch (SQLException e) {
            throw new NotificationStorageException("Failed to save notification", e);
        }
    }

    @Override
    public List<NotificationRow> findAllByRecipientId(int recipientId) {
        String sql = "SELECT NOTIFICATION_ID, RECIPIENT_ID, TYPE, FRIENDSHIP_ID, COMPLETION_ID, MESSAGE, IS_READ, CREATED_AT "
                   + "FROM NOTIFICATIONS WHERE RECIPIENT_ID = ? "
                   + "ORDER BY CREATED_AT DESC, NOTIFICATION_ID DESC";
        List<NotificationRow> rows = new ArrayList<>();
        try (PreparedStatement ps = connections.get().prepareStatement(sql)) {
            ps.setInt(1, recipientId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rows.add(new NotificationRow(
                        rs.getLong("NOTIFICATION_ID"),
                        rs.getInt("RECIPIENT_ID"),
                        NotificationType.valueOf(rs.getString("TYPE")),
                        (Integer) rs.getObject("FRIENDSHIP_ID"),
                        (Integer) rs.getObject("COMPLETION_ID"),
                        rs.getString("MESSAGE"),
                        rs.getBoolean("IS_READ"),
                        rs.getTimestamp("CREATED_AT").getTime()));
                }
            }
            return rows;
        } catch (SQLException e) {
            throw new NotificationStorageException("Failed to list notifications", e);
        }
    }

    @Override
    public boolean markRead(long notificationId, int recipientId) {
        String sql = "UPDATE NOTIFICATIONS SET IS_READ = TRUE, READ_AT = CURRENT_TIMESTAMP "
                   + "WHERE NOTIFICATION_ID = ? AND RECIPIENT_ID = ? AND IS_READ = FALSE";
        try (PreparedStatement ps = connections.get().prepareStatement(sql)) {
            ps.setLong(1, notificationId);
            ps.setInt(2, recipientId);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new NotificationStorageException("Failed to mark notification read", e);
        }
    }

    @Override
    public boolean existsForRecipient(long notificationId, int recipientId) {
        String sql = "SELECT 1 FROM NOTIFICATIONS WHERE NOTIFICATION_ID = ? AND RECIPIENT_ID = ?";
        try (PreparedStatement ps = connections.get().prepareStatement(sql)) {
            ps.setLong(1, notificationId);
            ps.setInt(2, recipientId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new NotificationStorageException("Failed to look up notification", e);
        }
    }

    @Override
    public int markAllReadByRecipientId(int recipientId) {
        String sql = "UPDATE NOTIFICATIONS SET IS_READ = TRUE, READ_AT = CURRENT_TIMESTAMP "
                   + "WHERE RECIPIENT_ID = ? AND IS_READ = FALSE";
        try (PreparedStatement ps = connections.get().prepareStatement(sql)) {
            ps.setInt(1, recipientId);
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new NotificationStorageException("Failed to mark all read", e);
        }
    }

    @Override
    public boolean existsByRecipientIdAndCompletionIdAndType(int recipientId, int completionId,
                                                             NotificationType type) {
        String sql = "SELECT 1 FROM NOTIFICATIONS WHERE RECIPIENT_ID = ? AND COMPLETION_ID = ? AND TYPE = ?";
        try (PreparedStatement ps = connections.get().prepareStatement(sql)) {
            ps.setInt(1, recipientId);
            ps.setInt(2, completionId);
            ps.setString(3, type.name());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new NotificationStorageException("Failed to check notification", e);
        }
    }
}