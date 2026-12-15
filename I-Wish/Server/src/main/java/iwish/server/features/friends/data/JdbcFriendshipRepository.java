package iwish.server.features.friends.data;

import iwish.server.features.friends.domain.FriendsError;
import iwish.server.features.friends.domain.FriendsException;
import iwish.server.features.friends.domain.Friendship;
import iwish.server.features.friends.domain.FriendshipRepository;
import iwish.server.features.friends.domain.FriendshipStatus;
import iwish.server.features.friends.domain.UserPair;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

public final class JdbcFriendshipRepository implements FriendshipRepository {
    private static final String UNIQUE_VIOLATION = "23505";

    private static final String COLUMNS =
            "FRIENDSHIP_ID, USER_LOW_ID, USER_HIGH_ID, REQUESTER_ID, STATUS, CREATED_AT";

    private static final String FIND_BY_PAIR =
            "SELECT " + COLUMNS + " FROM FRIENDSHIPS WHERE USER_LOW_ID = ? AND USER_HIGH_ID = ?";

    private static final String FIND_ACCEPTED_BY_USER =
            "SELECT " + COLUMNS + " FROM FRIENDSHIPS"
            + " WHERE STATUS = 'ACCEPTED' AND (USER_LOW_ID = ? OR USER_HIGH_ID = ?)";

    private static final String FIND_PENDING_BY_RECIPIENT =
            "SELECT " + COLUMNS + " FROM FRIENDSHIPS"
            + " WHERE STATUS = 'PENDING' AND REQUESTER_ID <> ? AND (USER_LOW_ID = ? OR USER_HIGH_ID = ?)"
            + " ORDER BY CREATED_AT DESC";

    private static final String INSERT =
            "INSERT INTO FRIENDSHIPS (USER_LOW_ID, USER_HIGH_ID, REQUESTER_ID, STATUS) VALUES (?, ?, ?, ?)";

    private static final String UPDATE =
            "UPDATE FRIENDSHIPS SET REQUESTER_ID = ?, STATUS = ? WHERE FRIENDSHIP_ID = ?";

    private final Supplier<Connection> connections;

    public JdbcFriendshipRepository(Supplier<Connection> connections) {
        this.connections = Objects.requireNonNull(connections, "connections");
    }

    @Override
    public Optional<Friendship> findByPair(UserPair pair) {
        try (PreparedStatement statement = connections.get().prepareStatement(FIND_BY_PAIR)) {
            statement.setInt(1, pair.lowId());
            statement.setInt(2, pair.highId());
            List<Friendship> rows = readAll(statement);
            return rows.isEmpty() ? Optional.empty() : Optional.of(rows.get(0));
        } catch (SQLException e) {
            throw new FriendsDataException("Could not load friendship for " + pair, e);
        }
    }

    @Override
    public List<Friendship> findAllAcceptedByUserId(int userId) {
        try (PreparedStatement statement = connections.get().prepareStatement(FIND_ACCEPTED_BY_USER)) {
            statement.setInt(1, userId);
            statement.setInt(2, userId);
            return readAll(statement);
        } catch (SQLException e) {
            throw new FriendsDataException("Could not load friends of user " + userId, e);
        }
    }

    @Override
    public List<Friendship> findPendingByRecipientId(int userId) {
        try (PreparedStatement statement = connections.get().prepareStatement(FIND_PENDING_BY_RECIPIENT)) {
            statement.setInt(1, userId);
            statement.setInt(2, userId);
            statement.setInt(3, userId);
            return readAll(statement);
        } catch (SQLException e) {
            throw new FriendsDataException("Could not load friend requests of user " + userId, e);
        }
    }

    @Override
    public Friendship insert(Friendship friendship) {
        try (PreparedStatement statement =
                     connections.get().prepareStatement(INSERT, Statement.RETURN_GENERATED_KEYS)) {
            statement.setInt(1, friendship.pair().lowId());
            statement.setInt(2, friendship.pair().highId());
            statement.setInt(3, friendship.requesterId());
            statement.setString(4, friendship.status().name());
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new FriendsDataException("No id returned for new friendship", null);
                }
                return friendship.withId(keys.getInt(1));
            }
        } catch (SQLException e) {
            if (UNIQUE_VIOLATION.equals(e.getSQLState())) {
                throw new FriendsException(FriendsError.REQUEST_ALREADY_PENDING);
            }
            throw new FriendsDataException("Could not save friendship for " + friendship.pair(), e);
        }
    }

    @Override
    public void update(Friendship friendship) {
        if (friendship.id() == null) {
            throw new IllegalArgumentException("Cannot update a friendship that was never saved");
        }
        try (PreparedStatement statement = connections.get().prepareStatement(UPDATE)) {
            statement.setInt(1, friendship.requesterId());
            statement.setString(2, friendship.status().name());
            statement.setInt(3, friendship.id());
            if (statement.executeUpdate() != 1) {
                throw new FriendsDataException("Friendship " + friendship.id() + " no longer exists", null);
            }
        } catch (SQLException e) {
            throw new FriendsDataException("Could not update friendship " + friendship.id(), e);
        }
    }

    private static List<Friendship> readAll(PreparedStatement statement) throws SQLException {
        List<Friendship> rows = new ArrayList<>();
        try (ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                rows.add(map(resultSet));
            }
        }
        return rows;
    }

    private static Friendship map(ResultSet row) throws SQLException {
        Timestamp createdAt = row.getTimestamp("CREATED_AT");
        Instant created = createdAt == null ? null : createdAt.toInstant();
        return Friendship.restore(
                row.getInt("FRIENDSHIP_ID"),
                UserPair.of(row.getInt("USER_LOW_ID"), row.getInt("USER_HIGH_ID")),
                row.getInt("REQUESTER_ID"),
                FriendshipStatus.valueOf(row.getString("STATUS")),
                created);
    }
}
