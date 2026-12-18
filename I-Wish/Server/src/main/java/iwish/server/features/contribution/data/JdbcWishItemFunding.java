package iwish.server.features.contribution.data;

import iwish.server.features.contribution.domain.FundingResult;
import iwish.server.features.contribution.domain.WishItemFunding;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

public final class JdbcWishItemFunding implements WishItemFunding {

    private static final String OWNER =
            "SELECT OWNER_ID FROM WISH_ITEMS WHERE WISH_ITEM_ID = ?";
    private static final String ITEM_NAME =
            "SELECT p.NAME FROM WISH_ITEMS w JOIN PRODUCTS p ON p.PRODUCT_ID = w.PRODUCT_ID WHERE w.WISH_ITEM_ID = ?";
    private static final String LOCK_OPEN_ITEM =
            "UPDATE WISH_ITEMS SET UPDATED_AT = CURRENT_TIMESTAMP WHERE WISH_ITEM_ID = ? AND STATUS = 'OPEN'";
    private static final String REMAINING =
            "SELECT w.TARGET_PRICE - COALESCE((SELECT SUM(c.AMOUNT) FROM CONTRIBUTIONS c "
                    + "WHERE c.WISH_ITEM_ID = w.WISH_ITEM_ID), 0) FROM WISH_ITEMS w WHERE w.WISH_ITEM_ID = ?";
    private static final String USER_NAME =
            "SELECT FULL_NAME FROM USERS WHERE USER_ID = ?";
    private static final String MARK_FUNDED =
            "UPDATE WISH_ITEMS SET STATUS = 'FUNDED' WHERE WISH_ITEM_ID = ?";

    private final Supplier<Connection> connections;

    public JdbcWishItemFunding(Supplier<Connection> connections) {
        this.connections = Objects.requireNonNull(connections, "connections");
    }

    @Override
    public Optional<Integer> findOwnerId(int wishItemId) {
        try (PreparedStatement statement = connections.get().prepareStatement(OWNER)) {
            statement.setInt(1, wishItemId);
            try (ResultSet row = statement.executeQuery()) {
                return row.next() ? Optional.of(row.getInt(1)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new ContributionDataException("Could not find the owner of wish item " + wishItemId, e);
        }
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
    public BigDecimal remaining(int wishItemId) {
        try {
            return remaining(connections.get(), wishItemId);
        } catch (SQLException e) {
            throw new ContributionDataException("Could not read what is left on wish item " + wishItemId, e);
        }
    }

    @Override
    public String findUserName(int userId) {
        try (PreparedStatement statement = connections.get().prepareStatement(USER_NAME)) {
            statement.setInt(1, userId);
            try (ResultSet row = statement.executeQuery()) {
                return row.next() ? row.getString(1) : "A friend";
            }
        } catch (SQLException e) {
            throw new ContributionDataException("Could not read the name of user " + userId, e);
        }
    }

    @Override
    public FundingResult addToCollected(int wishItemId, BigDecimal amount) {
        Connection connection = connections.get();
        try {
            if (update(connection, LOCK_OPEN_ITEM, wishItemId) == 0) {
                return FundingResult.NOT_OPEN;
            }
            BigDecimal remaining = remaining(connection, wishItemId);
            int comparison = amount.compareTo(remaining);
            if (comparison > 0) {
                return FundingResult.EXCEEDS_REMAINING;
            }
            if (comparison < 0) {
                return FundingResult.ADDED;
            }
            update(connection, MARK_FUNDED, wishItemId);
            return FundingResult.FULLY_FUNDED;
        } catch (SQLException e) {
            throw new ContributionDataException("Could not fund wish item " + wishItemId, e);
        }
    }

    private static int update(Connection connection, String sql, int wishItemId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, wishItemId);
            return statement.executeUpdate();
        }
    }

    private static BigDecimal remaining(Connection connection, int wishItemId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(REMAINING)) {
            statement.setInt(1, wishItemId);
            try (ResultSet row = statement.executeQuery()) {
                row.next();
                return row.getBigDecimal(1);
            }
        }
    }
}
