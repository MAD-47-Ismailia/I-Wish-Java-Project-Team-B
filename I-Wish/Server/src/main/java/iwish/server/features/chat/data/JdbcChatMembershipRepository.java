package iwish.server.features.chat.data;

import iwish.server.features.chat.domain.ChatMembershipRepository;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.function.Supplier;

public class JdbcChatMembershipRepository implements ChatMembershipRepository {
    private final Supplier<Connection> connections;

    public JdbcChatMembershipRepository(Supplier<Connection> connections) {
        this.connections = connections;
    }

    @Override
    public boolean leave(int roomId, int userId) {
        String sql = "UPDATE chat_room_members SET left_at = CURRENT_TIMESTAMP "
                   + "WHERE chat_room_id = ? AND user_id = ? AND left_at IS NULL";
        try (PreparedStatement ps = connections.get().prepareStatement(sql)) {
            ps.setInt(1, roomId);
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to leave chat", e);
        }
    }
}
