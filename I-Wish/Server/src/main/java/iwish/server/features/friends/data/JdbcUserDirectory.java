package iwish.server.features.friends.data;

import iwish.server.features.friends.domain.UserDirectory;
import iwish.server.features.friends.domain.UserProfile;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;

public final class JdbcUserDirectory implements UserDirectory {
    private static final String ACTIVE = "IS_ACTIVE = TRUE AND DELETED_AT IS NULL";

    private static final String EXISTS =
            "SELECT 1 FROM USERS WHERE USER_ID = ? AND " + ACTIVE;

    private static final String PROFILES_PREFIX =
            "SELECT USER_ID, USERNAME, FULL_NAME, AVATAR_URL FROM USERS WHERE " + ACTIVE + " AND USER_ID IN (";

    private final Supplier<Connection> connections;

    public JdbcUserDirectory(Supplier<Connection> connections) {
        this.connections = Objects.requireNonNull(connections, "connections");
    }

    @Override
    public boolean isActiveUser(int userId) {
        try (PreparedStatement statement = connections.get().prepareStatement(EXISTS)) {
            statement.setInt(1, userId);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        } catch (SQLException e) {
            throw new FriendsDataException("Could not check user " + userId, e);
        }
    }

    @Override
    public Map<Integer, UserProfile> findProfiles(Collection<Integer> userIds) {
        Set<Integer> ids = new LinkedHashSet<>(userIds);
        if (ids.isEmpty()) {
            return Collections.emptyMap();
        }
        String placeholders = ids.stream().map(id -> "?").collect(Collectors.joining(", "));
        List<Integer> orderedIds = List.copyOf(ids);
        try (PreparedStatement statement = connections.get().prepareStatement(PROFILES_PREFIX + placeholders + ")")) {
            for (int i = 0; i < orderedIds.size(); i++) {
                statement.setInt(i + 1, orderedIds.get(i));
            }
            Map<Integer, UserProfile> profiles = new HashMap<>();
            try (ResultSet row = statement.executeQuery()) {
                while (row.next()) {
                    UserProfile profile = new UserProfile(
                            row.getInt("USER_ID"),
                            row.getString("USERNAME"),
                            row.getString("FULL_NAME"),
                            row.getString("AVATAR_URL"));
                    profiles.put(profile.userId(), profile);
                }
            }
            return profiles;
        } catch (SQLException e) {
            throw new FriendsDataException("Could not load user profiles", e);
        }
    }
}
