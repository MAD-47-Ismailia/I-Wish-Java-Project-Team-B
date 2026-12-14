package iwish.server.features.contribution.data;

import iwish.server.features.contribution.domain.RefundRepository;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

public final class JdbcRefundRepository implements RefundRepository {
    private static final String ITEM_NAME =
            "SELECT p.NAME FROM WISH_ITEMS w JOIN PRODUCTS p ON p.PRODUCT_ID = w.PRODUCT_ID"
            + " WHERE w.WISH_ITEM_ID = ?";

    private static final String CONTRIBUTORS =
            "SELECT DISTINCT CONTRIBUTOR_ID FROM CONTRIBUTIONS WHERE WISH_ITEM_ID = ? ORDER BY CONTRIBUTOR_ID";

    private static final String ACTIVE_ITEMS_FUNDED_BY =
            "SELECT w.WISH_ITEM_ID, w.STATUS, p.NAME FROM WISH_ITEMS w"
            + " JOIN PRODUCTS p ON p.PRODUCT_ID = w.PRODUCT_ID"
            + " WHERE w.OWNER_ID = ? AND w.STATUS IN ('OPEN', 'FUNDED')"
            + " AND EXISTS (SELECT 1 FROM CONTRIBUTIONS c"
            + " WHERE c.WISH_ITEM_ID = w.WISH_ITEM_ID AND c.CONTRIBUTOR_ID = ?)"
            + " ORDER BY w.WISH_ITEM_ID";

    private static final String DELETE_ALL_CONTRIBUTIONS =
            "DELETE FROM CONTRIBUTIONS WHERE WISH_ITEM_ID = ?";

    private static final String DELETE_CONTRIBUTIONS =
            "DELETE FROM CONTRIBUTIONS WHERE WISH_ITEM_ID = ? AND CONTRIBUTOR_ID = ?";

    private static final String VIDEO_FILES =
            "SELECT FILE_PATH FROM GIFT_VIDEOS WHERE COMPLETION_ID IN"
            + " (SELECT COMPLETION_ID FROM GIFT_COMPLETIONS WHERE WISH_ITEM_ID = ?)";

    private static final String DELETE_VIDEO =
            "DELETE FROM GIFT_VIDEOS WHERE COMPLETION_ID IN"
            + " (SELECT COMPLETION_ID FROM GIFT_COMPLETIONS WHERE WISH_ITEM_ID = ?)";

    private static final String DELETE_COMPLETION =
            "DELETE FROM GIFT_COMPLETIONS WHERE WISH_ITEM_ID = ?";

    private static final String REOPEN =
            "UPDATE WISH_ITEMS SET STATUS = 'OPEN', UPDATED_AT = CURRENT_TIMESTAMP"
            + " WHERE WISH_ITEM_ID = ? AND STATUS = 'FUNDED'";

    private static final String LEAVE_SECRET_ROOM =
            "UPDATE CHAT_ROOM_MEMBERS SET LEFT_AT = CURRENT_TIMESTAMP"
            + " WHERE USER_ID = ? AND LEFT_AT IS NULL AND CHAT_ROOM_ID IN"
            + " (SELECT CHAT_ROOM_ID FROM CHAT_ROOMS WHERE WISH_ITEM_ID = ?)";

    private final Supplier<Connection> connections;

    public JdbcRefundRepository(Supplier<Connection> connections) {
        this.connections = Objects.requireNonNull(connections, "connections");
    }

    @Override
    public String findItemName(int wishItemId) {
        try (PreparedStatement statement = connections.get().prepareStatement(ITEM_NAME)) {
            statement.setInt(1, wishItemId);
            try (ResultSet row = statement.executeQuery()) {
                return row.next() ? row.getString(1) : "a gift";
            }
        } catch (SQLException e) {
            throw new ContributionDataException("Could not read the name of wish item " + wishItemId, e);
        }
    }

    @Override
    public List<Integer> findContributorIds(int wishItemId) {
        try (PreparedStatement statement = connections.get().prepareStatement(CONTRIBUTORS)) {
            statement.setInt(1, wishItemId);
            List<Integer> ids = new ArrayList<>();
            try (ResultSet row = statement.executeQuery()) {
                while (row.next()) {
                    ids.add(row.getInt(1));
                }
            }
            return ids;
        } catch (SQLException e) {
            throw new ContributionDataException("Could not list contributors of wish item " + wishItemId, e);
        }
    }

    @Override
    public List<ActiveItem> findActiveItemsFundedBy(int ownerId, int contributorId) {
        try (PreparedStatement statement = connections.get().prepareStatement(ACTIVE_ITEMS_FUNDED_BY)) {
            statement.setInt(1, ownerId);
            statement.setInt(2, contributorId);
            List<ActiveItem> items = new ArrayList<>();
            try (ResultSet row = statement.executeQuery()) {
                while (row.next()) {
                    items.add(new ActiveItem(
                            row.getInt("WISH_ITEM_ID"),
                            row.getString("NAME"),
                            "FUNDED".equals(row.getString("STATUS"))));
                }
            }
            return items;
        } catch (SQLException e) {
            throw new ContributionDataException(
                    "Could not find items of " + ownerId + " funded by " + contributorId, e);
        }
    }

    @Override
    public void deleteAllContributions(int wishItemId) {
        run(DELETE_ALL_CONTRIBUTIONS, wishItemId, null, "Could not cancel contributions of wish item " + wishItemId);
    }

    @Override
    public void deleteContributions(int wishItemId, int contributorId) {
        run(DELETE_CONTRIBUTIONS, wishItemId, contributorId,
                "Could not cancel contributions of user " + contributorId + " to wish item " + wishItemId);
    }

    @Override
    public List<String> deleteGiftVideo(int wishItemId) {
        List<String> paths = new ArrayList<>();
        try (PreparedStatement statement = connections.get().prepareStatement(VIDEO_FILES)) {
            statement.setInt(1, wishItemId);
            try (ResultSet row = statement.executeQuery()) {
                while (row.next()) {
                    paths.add(row.getString(1));
                }
            }
        } catch (SQLException e) {
            throw new ContributionDataException("Could not read the gift video of wish item " + wishItemId, e);
        }
        run(DELETE_VIDEO, wishItemId, null, "Could not delete the gift video of wish item " + wishItemId);
        return paths;
    }

    @Override
    public void deleteGiftCompletion(int wishItemId) {
        run(DELETE_COMPLETION, wishItemId, null, "Could not delete the completion of wish item " + wishItemId);
    }

    @Override
    public void reopenIfFunded(int wishItemId) {
        run(REOPEN, wishItemId, null, "Could not reopen wish item " + wishItemId);
    }

    @Override
    public void leaveSecretRoom(int wishItemId, int userId) {
        try (PreparedStatement statement = connections.get().prepareStatement(LEAVE_SECRET_ROOM)) {
            statement.setInt(1, userId);
            statement.setInt(2, wishItemId);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new ContributionDataException(
                    "Could not remove user " + userId + " from the secret room of wish item " + wishItemId, e);
        }
    }

    private void run(String sql, int firstId, Integer secondId, String failure) {
        try (PreparedStatement statement = connections.get().prepareStatement(sql)) {
            statement.setInt(1, firstId);
            if (secondId != null) {
                statement.setInt(2, secondId);
            }
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new ContributionDataException(failure, e);
        }
    }
}
