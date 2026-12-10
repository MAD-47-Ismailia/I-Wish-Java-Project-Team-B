package iwish.server.features.wishlist.data;

import iwish.server.features.wishlist.domain.CatalogRepository;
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

public final class JdbcCatalogRepository implements CatalogRepository {
    private static final String BASE_PRODUCT_SELECT =
            "SELECT p.PRODUCT_ID, p.CATEGORY_ID, c.NAME AS CATEGORY_NAME, "
            + "p.NAME, p.DESCRIPTION, p.PRICE, p.IMAGE_URL, p.SOURCE, p.EXTERNAL_ID, p.IS_ACTIVE "
            + "FROM PRODUCTS p "
            + "JOIN CATEGORIES c ON c.CATEGORY_ID = p.CATEGORY_ID ";

    private static final String FIND_ALL_ACTIVE =
            BASE_PRODUCT_SELECT + "WHERE p.IS_ACTIVE = TRUE ORDER BY c.NAME, p.NAME";

    private static final String FIND_ALL =
            BASE_PRODUCT_SELECT + "ORDER BY c.NAME, p.NAME";

    private static final String FIND_ACTIVE_BY_ID =
            BASE_PRODUCT_SELECT + "WHERE p.PRODUCT_ID = ? AND p.IS_ACTIVE = TRUE";

    private static final String FIND_ALL_CATEGORIES =
            "SELECT CATEGORY_ID, NAME, DESCRIPTION FROM CATEGORIES ORDER BY NAME";

    private static final String INSERT_PRODUCT =
            "INSERT INTO PRODUCTS (CATEGORY_ID, NAME, DESCRIPTION, PRICE, IMAGE_URL, SOURCE, EXTERNAL_ID) "
            + "VALUES (?, ?, ?, ?, ?, ?, ?)";

    private static final String UPDATE_PRODUCT =
            "UPDATE PRODUCTS SET CATEGORY_ID = ?, NAME = ?, DESCRIPTION = ?, "
            + "PRICE = ?, IMAGE_URL = ?, SOURCE = ?, EXTERNAL_ID = ?, UPDATED_AT = CURRENT_TIMESTAMP "
            + "WHERE PRODUCT_ID = ?";

    private static final String SET_ACTIVE =
            "UPDATE PRODUCTS SET IS_ACTIVE = ?, UPDATED_AT = CURRENT_TIMESTAMP WHERE PRODUCT_ID = ?";

    private final Supplier<Connection> connections;

    public JdbcCatalogRepository(Supplier<Connection> connections) {
        this.connections = Objects.requireNonNull(connections, "connections");
    }

    @Override
    public List<ProductRow> findAllActive() {
        return queryProducts(FIND_ALL_ACTIVE, null);
    }

    @Override
    public List<ProductRow> findAll() {
        return queryProducts(FIND_ALL, null);
    }

    @Override
    public Optional<ProductRow> findActiveById(int productId) {
        List<ProductRow> rows = queryProducts(FIND_ACTIVE_BY_ID, productId);
        return rows.isEmpty() ? Optional.empty() : Optional.of(rows.get(0));
    }

    @Override
    public List<CategoryRow> findAllCategories() {
        List<CategoryRow> categories = new ArrayList<>();
        try (PreparedStatement preparedStatement = connections.get().prepareStatement(FIND_ALL_CATEGORIES);
             ResultSet resultSet = preparedStatement.executeQuery()) {
            while (resultSet.next()) {
                categories.add(new CategoryRow(
                        resultSet.getInt("CATEGORY_ID"),
                        resultSet.getString("NAME"),
                        resultSet.getString("DESCRIPTION")));
            }
            return categories;
        } catch (SQLException e) {
            throw new WishlistDataException("Could not load catalog categories", e);
        }
    }

    @Override
    public int insertProduct(int categoryId, String name, String description, BigDecimal price,
                             String imageUrl, String source, String externalId) {
        try (PreparedStatement preparedStatement = connections.get()
                .prepareStatement(INSERT_PRODUCT, Statement.RETURN_GENERATED_KEYS)) {
            preparedStatement.setInt(1, categoryId);
            preparedStatement.setString(2, name);
            preparedStatement.setString(3, description);
            preparedStatement.setBigDecimal(4, price);
            preparedStatement.setString(5, imageUrl);
            preparedStatement.setString(6, source);
            preparedStatement.setString(7, externalId);
            preparedStatement.executeUpdate();
            try (ResultSet generatedKeys = preparedStatement.getGeneratedKeys()) {
                if (!generatedKeys.next()) {
                    throw new WishlistDataException("No product id generated", null);
                }
                return generatedKeys.getInt(1);
            }
        } catch (SQLException e) {
            throw new WishlistDataException("Could not insert product " + name, e);
        }
    }

    @Override
    public boolean updateProduct(int productId, int categoryId, String name, String description,
                                 BigDecimal price, String imageUrl, String source, String externalId) {
        try (PreparedStatement preparedStatement = connections.get().prepareStatement(UPDATE_PRODUCT)) {
            preparedStatement.setInt(1, categoryId);
            preparedStatement.setString(2, name);
            preparedStatement.setString(3, description);
            preparedStatement.setBigDecimal(4, price);
            preparedStatement.setString(5, imageUrl);
            preparedStatement.setString(6, source);
            preparedStatement.setString(7, externalId);
            preparedStatement.setInt(8, productId);
            return preparedStatement.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new WishlistDataException("Could not update product " + productId, e);
        }
    }

    @Override
    public boolean setActive(int productId, boolean active) {
        try (PreparedStatement preparedStatement = connections.get().prepareStatement(SET_ACTIVE)) {
            preparedStatement.setBoolean(1, active);
            preparedStatement.setInt(2, productId);
            return preparedStatement.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new WishlistDataException("Could not set active flag on product " + productId, e);
        }
    }

    private List<ProductRow> queryProducts(String sql, Integer productId) {
        List<ProductRow> rows = new ArrayList<>();
        try (PreparedStatement preparedStatement = connections.get().prepareStatement(sql)) {
            if (productId != null) {
                preparedStatement.setInt(1, productId);
            }
            try (ResultSet resultSet = preparedStatement.executeQuery()) {
                while (resultSet.next()) {
                    rows.add(mapProduct(resultSet));
                }
            }
            return rows;
        } catch (SQLException e) {
            throw new WishlistDataException("Could not load catalog products", e);
        }
    }

    private static ProductRow mapProduct(ResultSet resultSet) throws SQLException {
        return new ProductRow(
                resultSet.getInt("PRODUCT_ID"),
                resultSet.getInt("CATEGORY_ID"),
                resultSet.getString("CATEGORY_NAME"),
                resultSet.getString("NAME"),
                resultSet.getString("DESCRIPTION"),
                resultSet.getBigDecimal("PRICE"),
                resultSet.getString("IMAGE_URL"),
                resultSet.getString("SOURCE"),
                resultSet.getString("EXTERNAL_ID"),
                resultSet.getBoolean("IS_ACTIVE"));
    }
}
