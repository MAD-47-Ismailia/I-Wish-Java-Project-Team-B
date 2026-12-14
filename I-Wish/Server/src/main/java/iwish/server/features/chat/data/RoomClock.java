package iwish.server.features.chat.data;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;

final class RoomClock {
    private RoomClock() {
    }

    static Timestamp newestSentAt(Connection connection, int roomId) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "SELECT MAX(sent_at) FROM messages WHERE chat_room_id = ?")) {
            ps.setInt(1, roomId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getTimestamp(1) : null;
            }
        }
    }

    static Timestamp nextSentAt(Connection connection, int roomId) throws SQLException {
        Timestamp now = new Timestamp(System.currentTimeMillis());
        Timestamp newest = newestSentAt(connection, roomId);
        if (newest != null && !now.after(newest)) {
            return Timestamp.from(newest.toInstant().plusMillis(1));
        }
        return now;
    }

    static Timestamp readMarker(Connection connection, int roomId) throws SQLException {
        Timestamp newest = newestSentAt(connection, roomId);
        return newest != null ? newest : new Timestamp(System.currentTimeMillis());
    }
}
