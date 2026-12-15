package iwish.server.features.chat.data;

import iwish.server.features.chat.domain.ChatDeletionRepository;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.function.Supplier;

public class JdbcChatDeletionRepository implements ChatDeletionRepository {
    private final Supplier<Connection> connections;

    public JdbcChatDeletionRepository(Supplier<Connection> connections) {
        this.connections = connections;
    }

    @Override
    public boolean softDeleteOwnMessage(int roomId, long messageId, int userId) {
        String sql = "UPDATE messages SET deleted_at = CURRENT_TIMESTAMP "
                   + "WHERE message_id = ? AND chat_room_id = ? AND sender_id = ? AND deleted_at IS NULL";
        try (PreparedStatement ps = connections.get().prepareStatement(sql)) {
            ps.setLong(1, messageId);
            ps.setInt(2, roomId);
            ps.setInt(3, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to delete message", e);
        }
    }

    @Override
    public void clearRoomFor(int roomId, int userId) {
        long newest = newestMessageId(roomId);
        String update = "UPDATE chat_room_members SET cleared_before_message_id = ?, "
                      + "last_read_at = ? WHERE chat_room_id = ? AND user_id = ?";
        String insert = "INSERT INTO chat_room_members (chat_room_id, user_id, last_read_at, cleared_before_message_id) "
                      + "VALUES (?, ?, ?, ?)";
        try {
            Timestamp readUpTo = RoomClock.readMarker(connections.get(), roomId);
            int changed;
            try (PreparedStatement ps = connections.get().prepareStatement(update)) {
                ps.setLong(1, newest);
                ps.setTimestamp(2, readUpTo);
                ps.setInt(3, roomId);
                ps.setInt(4, userId);
                changed = ps.executeUpdate();
            }
            if (changed == 0) {
                try (PreparedStatement ps = connections.get().prepareStatement(insert)) {
                    ps.setInt(1, roomId);
                    ps.setInt(2, userId);
                    ps.setTimestamp(3, readUpTo);
                    ps.setLong(4, newest);
                    ps.executeUpdate();
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to clear chat", e);
        }
    }

    @Override
    public long findClearedBefore(int roomId, int userId) {
        String sql = "SELECT cleared_before_message_id FROM chat_room_members WHERE chat_room_id = ? AND user_id = ?";
        try (PreparedStatement ps = connections.get().prepareStatement(sql)) {
            ps.setInt(1, roomId);
            ps.setInt(2, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getLong(1);
                }
                return 0L;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to read cleared chat position", e);
        }
    }

    private long newestMessageId(int roomId) {
        String sql = "SELECT MAX(message_id) FROM messages WHERE chat_room_id = ?";
        try (PreparedStatement ps = connections.get().prepareStatement(sql)) {
            ps.setInt(1, roomId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0L;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to find the newest message", e);
        }
    }
}
