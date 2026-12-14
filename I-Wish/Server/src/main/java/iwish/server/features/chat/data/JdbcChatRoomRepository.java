package iwish.server.features.chat.data;

import iwish.common.chat.ChatRoomType;
import iwish.server.features.chat.domain.ChatRoomRecord;
import iwish.server.features.chat.domain.ChatRoomRepository;
import iwish.server.features.chat.domain.RoomUnread;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

public class JdbcChatRoomRepository implements ChatRoomRepository {
    private static final String SELECT =
        "SELECT chat_room_id, type, user_low_id, user_high_id, wish_item_id FROM chat_rooms ";
    private final Supplier<Connection> connections;

    public JdbcChatRoomRepository(Supplier<Connection> connections) {
        this.connections = connections;
    }

    @Override
    public Optional<ChatRoomRecord> findById(int roomId) {
        return findOne(SELECT + "WHERE chat_room_id = ?", roomId);
    }

    @Override
    public Optional<ChatRoomRecord> findDirect(int userLowId, int userHighId) {
        return findOne(SELECT + "WHERE type = 'DIRECT' AND user_low_id = ? AND user_high_id = ?",
                userLowId, userHighId);
    }

    @Override
    public Optional<ChatRoomRecord> findSecretByWishItem(int wishItemId) {
        return findOne(SELECT + "WHERE type = 'GIFT_SECRET' AND wish_item_id = ?", wishItemId);
    }

    @Override
    public int createDirect(int userLowId, int userHighId, int createdBy) {
        return insert("INSERT INTO chat_rooms (type, user_low_id, user_high_id, created_by) "
                    + "VALUES ('DIRECT', ?, ?, ?)", userLowId, userHighId, createdBy);
    }

    @Override
    public int createSecret(int wishItemId, int createdBy) {
        return insert("INSERT INTO chat_rooms (type, wish_item_id, created_by) "
                    + "VALUES ('GIFT_SECRET', ?, ?)", wishItemId, createdBy);
    }

    /** True only for an active member: someone who left (left_at set) is not a member until they join again. */
    @Override
    public boolean isMember(int roomId, int userId) {
        String sql = "SELECT 1 FROM chat_room_members "
                   + "WHERE chat_room_id = ? AND user_id = ? AND left_at IS NULL";
        try (PreparedStatement ps = connections.get().prepareStatement(sql)) {
            ps.setInt(1, roomId);
            ps.setInt(2, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to check membership", e);
        }
    }

    /**
     * Adds the user, or lets them back in when a row from an earlier visit exists (left_at is cleared
     * and joined_at restarts). A kept cleared_before_message_id still hides what they cleared.
     */
    @Override
    public void addMember(int roomId, int userId) {
        String rejoin = "UPDATE chat_room_members SET left_at = NULL, joined_at = CURRENT_TIMESTAMP "
                      + "WHERE chat_room_id = ? AND user_id = ?";
        String insert = "INSERT INTO chat_room_members (chat_room_id, user_id) VALUES (?, ?)";
        try {
            int changed;
            try (PreparedStatement ps = connections.get().prepareStatement(rejoin)) {
                ps.setInt(1, roomId);
                ps.setInt(2, userId);
                changed = ps.executeUpdate();
            }
            if (changed == 0) {
                try (PreparedStatement ps = connections.get().prepareStatement(insert)) {
                    ps.setInt(1, roomId);
                    ps.setInt(2, userId);
                    ps.executeUpdate();
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to add member", e);
        }
    }

    @Override
    public List<Integer> findMemberIds(int roomId) {
        String sql = "SELECT user_id FROM chat_room_members WHERE chat_room_id = ? AND left_at IS NULL";
        List<Integer> ids = new ArrayList<>();
        try (PreparedStatement ps = connections.get().prepareStatement(sql)) {
            ps.setInt(1, roomId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ids.add(rs.getInt("user_id"));
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to load room members", e);
        }
        return ids;
    }

    @Override
    public Map<Integer, String> findUserNames(List<Integer> userIds) {
        Map<Integer, String> names = new LinkedHashMap<>();
        if (userIds == null || userIds.isEmpty()) {
            return names;
        }
        StringBuilder sql = new StringBuilder("SELECT user_id, full_name FROM users WHERE user_id IN (");
        for (int i = 0; i < userIds.size(); i++) {
            sql.append(i == 0 ? "?" : ", ?");
        }
        sql.append(")");
        Map<Integer, String> found = new LinkedHashMap<>();
        try (PreparedStatement ps = connections.get().prepareStatement(sql.toString())) {
            for (int i = 0; i < userIds.size(); i++) {
                ps.setInt(i + 1, userIds.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    found.put(rs.getInt("user_id"), rs.getString("full_name"));
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to load member names", e);
        }
        for (Integer id : userIds) {
            if (found.containsKey(id)) {
                names.put(id, found.get(id));
            }
        }
        return names;
    }

    @Override
    public List<RoomUnread> findDirectRoomsWithUnread(int userId) {
        String sql = "SELECT r.chat_room_id, r.user_low_id, r.user_high_id, COUNT(m.message_id) AS unread "
                   + "FROM chat_rooms r "
                   + "LEFT JOIN chat_room_members mem ON mem.chat_room_id = r.chat_room_id AND mem.user_id = ? "
                   + "LEFT JOIN messages m ON m.chat_room_id = r.chat_room_id AND m.sender_id <> ? "
                   + "AND m.deleted_at IS NULL AND (mem.last_read_at IS NULL OR m.sent_at > mem.last_read_at) "
                   + "WHERE r.type = 'DIRECT' AND (r.user_low_id = ? OR r.user_high_id = ?) "
                   + "GROUP BY r.chat_room_id, r.user_low_id, r.user_high_id";
        List<RoomUnread> result = new ArrayList<>();
        try (PreparedStatement ps = connections.get().prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, userId);
            ps.setInt(3, userId);
            ps.setInt(4, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int low = rs.getInt("user_low_id");
                    int high = rs.getInt("user_high_id");
                    int other = (low == userId) ? high : low;
                    result.add(new RoomUnread(rs.getInt("chat_room_id"), other, rs.getInt("unread")));
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to load unread counts", e);
        }
        return result;
    }

    @Override
    public void markRead(int roomId, int userId) {
        String update = "UPDATE chat_room_members SET last_read_at = CURRENT_TIMESTAMP "
                      + "WHERE chat_room_id = ? AND user_id = ?";
        String insert = "INSERT INTO chat_room_members (chat_room_id, user_id, last_read_at) "
                      + "VALUES (?, ?, CURRENT_TIMESTAMP)";
        try {
            int changed;
            try (PreparedStatement ps = connections.get().prepareStatement(update)) {
                ps.setInt(1, roomId);
                ps.setInt(2, userId);
                changed = ps.executeUpdate();
            }
            if (changed == 0) {
                try (PreparedStatement ps = connections.get().prepareStatement(insert)) {
                    ps.setInt(1, roomId);
                    ps.setInt(2, userId);
                    ps.executeUpdate();
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to mark room read", e);
        }
    }

    private Optional<ChatRoomRecord> findOne(String sql, int... params) {
        try (PreparedStatement ps = connections.get().prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) ps.setInt(i + 1, params[i]);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return Optional.empty();
                return Optional.of(new ChatRoomRecord(
                    rs.getInt("chat_room_id"),
                    ChatRoomType.valueOf(rs.getString("type")),
                    (Integer) rs.getObject("user_low_id"),
                    (Integer) rs.getObject("user_high_id"),
                    (Integer) rs.getObject("wish_item_id")));
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to load chat room", e);
        }
    }

    private int insert(String sql, int... params) {
        try (PreparedStatement ps = connections.get().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            for (int i = 0; i < params.length; i++) ps.setInt(i + 1, params[i]);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) return keys.getInt(1);
                throw new IllegalStateException("No chat_room_id returned");
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to create chat room", e);
        }
    }
}
