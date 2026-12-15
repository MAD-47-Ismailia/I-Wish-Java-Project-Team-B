package iwish.server.features.chat.data;

import iwish.common.chat.ChatMessage;
import iwish.server.features.chat.domain.MessageRepository;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;

public class JdbcMessageRepository implements MessageRepository {
    private final Supplier<Connection> connections;

    public JdbcMessageRepository(Supplier<Connection> connections) {
        this.connections = connections;
    }

    @Override
    public ChatMessage insert(int roomId, int senderId, String body) {
        String sql = "INSERT INTO messages (chat_room_id, sender_id, body, sent_at) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = connections.get().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, roomId);
            ps.setInt(2, senderId);
            ps.setString(3, body);
            ps.setTimestamp(4, RoomClock.nextSentAt(connections.get(), roomId));
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (!keys.next()) throw new IllegalStateException("No message_id returned");
                long id = keys.getLong(1);
                return findById(id);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to save message", e);
        }
    }

    @Override
    public List<ChatMessage> findPage(int roomId, Long beforeId, int limit) {
        String sql = "SELECT message_id, chat_room_id, sender_id, body, sent_at, deleted_at "
                   + "FROM messages WHERE chat_room_id = ? "
                   + (beforeId != null ? "AND message_id < ? " : "")
                   + "ORDER BY message_id DESC FETCH FIRST " + limit + " ROWS ONLY";
        List<ChatMessage> page = new ArrayList<>();
        try (PreparedStatement ps = connections.get().prepareStatement(sql)) {
            ps.setInt(1, roomId);
            if (beforeId != null) ps.setLong(2, beforeId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) page.add(map(rs));
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to load messages", e);
        }
        Collections.reverse(page);
        return page;
    }

    private ChatMessage findById(long id) throws SQLException {
        String sql = "SELECT message_id, chat_room_id, sender_id, body, sent_at, deleted_at "
                   + "FROM messages WHERE message_id = ?";
        try (PreparedStatement ps = connections.get().prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return map(rs);
            }
        }
    }

    private ChatMessage map(ResultSet rs) throws SQLException {
        return new ChatMessage(
            rs.getLong("message_id"),
            rs.getInt("chat_room_id"),
            rs.getInt("sender_id"),
            rs.getString("body"),
            rs.getTimestamp("sent_at").toInstant(),
            rs.getTimestamp("deleted_at") != null);
    }
}
