package iwish.server.features.wishlist.data;

import iwish.server.features.wishlist.domain.WishItemRepository;
import iwish.server.features.wishlist.domain.WishItemStatus;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

public final class JdbcWishItemRepository implements WishItemRepository {
    private static final String SQLSTATE_UNIQUE_VIOLATION = "23505";

    private static final String FIND_MY_ITEMS =
            "SELECT w.wish_item_id, w.owner_id, w.product_id, p.NAME AS product_name, "
            + "w.target_price, w.priority, w.note, w.status "
            + "FROM wish_items w "
            + "JOIN PRODUCTS p ON p.PRODUCT_ID = w.product_id "
            + "WHERE w.owner_id = ? "
            + "ORDER BY w.priority, w.wish_item_id";

    private static final String FRIEND_ITEMS_BASE =
            "SELECT w.wish_item_id, w.owner_id, w.product_id, p.NAME AS product_name, "
            + "w.target_price, COALESCE(SUM(c.AMOUNT), 0) AS collected, "
            + "w.priority, w.note, w.status "
            + "FROM wish_items w "
            + "JOIN PRODUCTS p ON p.PRODUCT_ID = w.product_id "
            + "LEFT JOIN CONTRIBUTIONS c ON c.WISH_ITEM_ID = w.wish_item_id ";

    private static final String FRIEND_ITEMS_GROUP =
            "GROUP BY w.wish_item_id, w.owner_id, w.product_id, p.NAME, "
            + "w.target_price, w.priority, w.note, w.status ";

    private static final String FIND_FRIEND_ITEMS =
            FRIEND_ITEMS_BASE
            + "WHERE w.owner_id = ? "
            + FRIEND_ITEMS_GROUP
            + "ORDER BY w.priority, w.wish_item_id";

    private static final String FIND_BY_ID =
            FRIEND_ITEMS_BASE
            + "WHERE w.wish_item_id = ? "
            + FRIEND_ITEMS_GROUP;

    private static final String FIND_OWNER_ID =
            "SELECT owner_id FROM wish_items WHERE wish_item_id = ?";

    private static final String INSERT =
            "INSERT INTO wish_items (owner_id, product_id, target_price, priority, note, status) "
            + "VALUES (?, ?, ?, ?, ?, 'OPEN')";

    private static final String UPDATE_NOTE =
            "UPDATE wish_items SET note = ?, updated_at = CURRENT_TIMESTAMP "
            + "WHERE wish_item_id = ? AND owner_id = ?";

    private static final String UPDATE_ITEM =
            "UPDATE wish_items SET priority = ?, note = ?, updated_at = CURRENT_TIMESTAMP "
            + "WHERE wish_item_id = ? AND owner_id = ?";

    private static final String HAS_CONTRIBUTIONS =
            "SELECT 1 FROM CONTRIBUTIONS WHERE WISH_ITEM_ID = ? FETCH FIRST 1 ROWS ONLY";

    private static final String DELETE_IF_NO_CONTRIB =
            "DELETE FROM wish_items WHERE wish_item_id = ? AND owner_id = ? "
            + "AND NOT EXISTS (SELECT 1 FROM CONTRIBUTIONS c WHERE c.WISH_ITEM_ID = wish_items.wish_item_id)";

    private static final String DELETE_ACTIVE =
            "DELETE FROM wish_items WHERE wish_item_id = ? AND owner_id = ? AND status <> 'BOUGHT'";

    private static final String CLEAR_WITHOUT_CONTRIB =
            "DELETE FROM wish_items WHERE owner_id = ? "
            + "AND NOT EXISTS (SELECT 1 FROM CONTRIBUTIONS c WHERE c.WISH_ITEM_ID = wish_items.wish_item_id)";

    private static final String TRANSITION_STATUS =
            "UPDATE wish_items SET status = ?, updated_at = CURRENT_TIMESTAMP "
            + "WHERE wish_item_id = ? AND status = ?";

    private final Supplier<Connection> connections;

    public JdbcWishItemRepository(Supplier<Connection> connections) {
        this.connections = Objects.requireNonNull(connections, "connections");
    }

    @Override
    public List<MyWishItemRow> findByOwnerId(int ownerId) {
        List<MyWishItemRow> rows = new ArrayList<>();
        try (PreparedStatement preparedStatement = connections.get().prepareStatement(FIND_MY_ITEMS)) {
            preparedStatement.setInt(1, ownerId);
            try (ResultSet resultSet = preparedStatement.executeQuery()) {
                while (resultSet.next()) {
                    rows.add(new MyWishItemRow(
                            resultSet.getInt("wish_item_id"),
                            resultSet.getInt("owner_id"),
                            resultSet.getInt("product_id"),
                            resultSet.getString("product_name"),
                            resultSet.getBigDecimal("target_price"),
                            resultSet.getInt("priority"),
                            resultSet.getString("note"),
                            WishItemStatus.valueOf(resultSet.getString("status"))));
                }
            }
            return rows;
        } catch (SQLException e) {
            throw new WishlistDataException("Could not load wishlist for owner " + ownerId, e);
        }
    }

    @Override
    public List<FriendWishItemRow> findByOwnerIdWithCollected(int ownerId) {
        return queryFriendRows(FIND_FRIEND_ITEMS, ownerId);
    }

    @Override
    public Optional<FriendWishItemRow> findById(int wishItemId) {
        List<FriendWishItemRow> rows = queryFriendRows(FIND_BY_ID, wishItemId);
        return rows.isEmpty() ? Optional.empty() : Optional.of(rows.get(0));
    }

    @Override
    public Optional<Integer> findOwnerId(int wishItemId) {
        try (PreparedStatement preparedStatement = connections.get().prepareStatement(FIND_OWNER_ID)) {
            preparedStatement.setInt(1, wishItemId);
            try (ResultSet resultSet = preparedStatement.executeQuery()) {
                return resultSet.next() ? Optional.of(resultSet.getInt("owner_id")) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new WishlistDataException("Could not find owner for wish item " + wishItemId, e);
        }
    }

    @Override
    public int insert(int ownerId, int productId, BigDecimal targetPrice, int priority, String note) {
        try (PreparedStatement preparedStatement = connections.get()
                .prepareStatement(INSERT, Statement.RETURN_GENERATED_KEYS)) {
            preparedStatement.setInt(1, ownerId);
            preparedStatement.setInt(2, productId);
            preparedStatement.setBigDecimal(3, targetPrice);
            preparedStatement.setInt(4, priority);
            preparedStatement.setString(5, note);
            preparedStatement.executeUpdate();
            try (ResultSet generatedKeys = preparedStatement.getGeneratedKeys()) {
                if (!generatedKeys.next()) {
                    throw new WishlistDataException("No wish_item_id returned", null);
                }
                return generatedKeys.getInt(1);
            }
        } catch (SQLException e) {
            if (SQLSTATE_UNIQUE_VIOLATION.equals(e.getSQLState())) {
                throw new IllegalStateException("Product is already in active wishlist", e);
            }
            throw new WishlistDataException("Could not insert wish item", e);
        }
    }

    @Override
    public boolean updateNote(int wishItemId, int ownerId, String note) {
        try (PreparedStatement preparedStatement = connections.get().prepareStatement(UPDATE_NOTE)) {
            preparedStatement.setString(1, note);
            preparedStatement.setInt(2, wishItemId);
            preparedStatement.setInt(3, ownerId);
            return preparedStatement.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new WishlistDataException("Could not update note for wish item " + wishItemId, e);
        }
    }

    @Override
    public boolean updateItem(int wishItemId, int ownerId, Integer priority, String note) {
        if (priority == null) {
            return updateNote(wishItemId, ownerId, note);
        }
        try (PreparedStatement preparedStatement = connections.get().prepareStatement(UPDATE_ITEM)) {
            preparedStatement.setInt(1, priority);
            preparedStatement.setString(2, note);
            preparedStatement.setInt(3, wishItemId);
            preparedStatement.setInt(4, ownerId);
            return preparedStatement.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new WishlistDataException("Could not update wish item " + wishItemId, e);
        }
    }

    @Override
    public boolean hasContributions(int wishItemId) {
        try (PreparedStatement preparedStatement = connections.get().prepareStatement(HAS_CONTRIBUTIONS)) {
            preparedStatement.setInt(1, wishItemId);
            try (ResultSet resultSet = preparedStatement.executeQuery()) {
                return resultSet.next();
            }
        } catch (SQLException e) {
            throw new WishlistDataException("Could not check contributions for wish item " + wishItemId, e);
        }
    }

    @Override
    public boolean deleteIfNoContributions(int wishItemId, int ownerId) {
        try (PreparedStatement preparedStatement = connections.get().prepareStatement(DELETE_IF_NO_CONTRIB)) {
            preparedStatement.setInt(1, wishItemId);
            preparedStatement.setInt(2, ownerId);
            return preparedStatement.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new WishlistDataException("Could not delete wish item " + wishItemId, e);
        }
    }

    @Override
    public boolean deleteActive(int wishItemId, int ownerId) {
        try (PreparedStatement preparedStatement = connections.get().prepareStatement(DELETE_ACTIVE)) {
            preparedStatement.setInt(1, wishItemId);
            preparedStatement.setInt(2, ownerId);
            return preparedStatement.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new WishlistDataException("Could not delete wish item " + wishItemId, e);
        }
    }

    @Override
    public int clearWithoutContributions(int ownerId) {
        try (PreparedStatement preparedStatement = connections.get().prepareStatement(CLEAR_WITHOUT_CONTRIB)) {
            preparedStatement.setInt(1, ownerId);
            return preparedStatement.executeUpdate();
        } catch (SQLException e) {
            throw new WishlistDataException("Could not clear wishlist for owner " + ownerId, e);
        }
    }

    @Override
    public boolean markFunded(int wishItemId) {
        return transitionStatus(wishItemId, WishItemStatus.OPEN, WishItemStatus.FUNDED);
    }

    @Override
    public boolean markBought(int wishItemId) {
        return transitionStatus(wishItemId, WishItemStatus.FUNDED, WishItemStatus.BOUGHT);
    }

    private boolean transitionStatus(int wishItemId, WishItemStatus expected, WishItemStatus next) {
        try (PreparedStatement preparedStatement = connections.get().prepareStatement(TRANSITION_STATUS)) {
            preparedStatement.setString(1, next.name());
            preparedStatement.setInt(2, wishItemId);
            preparedStatement.setString(3, expected.name());
            return preparedStatement.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new WishlistDataException("Could not transition wish item " + wishItemId, e);
        }
    }

    private List<FriendWishItemRow> queryFriendRows(String sql, int paramId) {
        List<FriendWishItemRow> rows = new ArrayList<>();
        try (PreparedStatement preparedStatement = connections.get().prepareStatement(sql)) {
            preparedStatement.setInt(1, paramId);
            try (ResultSet resultSet = preparedStatement.executeQuery()) {
                while (resultSet.next()) {
                    rows.add(new FriendWishItemRow(
                            resultSet.getInt("wish_item_id"),
                            resultSet.getInt("owner_id"),
                            resultSet.getInt("product_id"),
                            resultSet.getString("product_name"),
                            resultSet.getBigDecimal("target_price"),
                            resultSet.getBigDecimal("collected"),
                            resultSet.getInt("priority"),
                            resultSet.getString("note"),
                            WishItemStatus.valueOf(resultSet.getString("status"))));
                }
            }
            return rows;
        } catch (SQLException e) {
            throw new WishlistDataException("Could not load friend wishlist view", e);
        }
    }
}
