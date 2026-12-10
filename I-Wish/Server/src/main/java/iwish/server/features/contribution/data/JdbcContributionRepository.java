package iwish.server.features.contribution.data;

import iwish.server.features.contribution.domain.Contribution;
import iwish.server.features.contribution.domain.ContributionRepository;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

public final class JdbcContributionRepository implements ContributionRepository {
    private static final String INSERT =
            "INSERT INTO CONTRIBUTIONS (WISH_ITEM_ID, CONTRIBUTOR_ID, AMOUNT) VALUES (?, ?, ?)";

    private static final String FIND_BY_ITEM =
            "SELECT CONTRIBUTION_ID, WISH_ITEM_ID, CONTRIBUTOR_ID, AMOUNT, CREATED_AT"
            + " FROM CONTRIBUTIONS WHERE WISH_ITEM_ID = ? ORDER BY CREATED_AT, CONTRIBUTION_ID";

    private static final String EXISTS =
            "SELECT 1 FROM CONTRIBUTIONS WHERE WISH_ITEM_ID = ? AND CONTRIBUTOR_ID = ?"
            + " FETCH FIRST 1 ROWS ONLY";

    private final Supplier<Connection> connections;

    public JdbcContributionRepository(Supplier<Connection> connections) {
        this.connections = Objects.requireNonNull(connections, "connections");
    }

    @Override
    public Contribution insert(Contribution contribution) {
        try (PreparedStatement statement =
                     connections.get().prepareStatement(INSERT, Statement.RETURN_GENERATED_KEYS)) {
            statement.setInt(1, contribution.wishItemId());
            statement.setInt(2, contribution.contributorId());
            statement.setBigDecimal(3, contribution.amount());
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new ContributionDataException("No id returned for new contribution", null);
                }
                return contribution.withId(keys.getInt(1));
            }
        } catch (SQLException e) {
            throw new ContributionDataException(
                    "Could not save contribution to wish item " + contribution.wishItemId(), e);
        }
    }

    @Override
    public List<Contribution> findAllByWishItemId(int wishItemId) {
        try (PreparedStatement statement = connections.get().prepareStatement(FIND_BY_ITEM)) {
            statement.setInt(1, wishItemId);
            List<Contribution> rows = new ArrayList<>();
            try (ResultSet row = statement.executeQuery()) {
                while (row.next()) {
                    Timestamp createdAt = row.getTimestamp("CREATED_AT");
                    rows.add(Contribution.restore(
                            row.getInt("CONTRIBUTION_ID"),
                            row.getInt("WISH_ITEM_ID"),
                            row.getInt("CONTRIBUTOR_ID"),
                            row.getBigDecimal("AMOUNT"),
                            createdAt == null ? null : createdAt.toInstant()));
                }
            }
            return rows;
        } catch (SQLException e) {
            throw new ContributionDataException("Could not load contributions of wish item " + wishItemId, e);
        }
    }

    @Override
    public boolean existsByWishItemIdAndContributorId(int wishItemId, int contributorId) {
        try (PreparedStatement statement = connections.get().prepareStatement(EXISTS)) {
            statement.setInt(1, wishItemId);
            statement.setInt(2, contributorId);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        } catch (SQLException e) {
            throw new ContributionDataException("Could not check contributor " + contributorId, e);
        }
    }
}
