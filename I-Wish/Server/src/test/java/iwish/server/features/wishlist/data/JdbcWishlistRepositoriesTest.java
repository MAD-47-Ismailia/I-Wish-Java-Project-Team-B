package iwish.server.features.wishlist.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import iwish.server.features.wishlist.domain.CatalogRepository.ProductRow;
import iwish.server.features.wishlist.domain.WishItemRepository.FriendWishItemRow;
import iwish.server.features.wishlist.domain.WishItemRepository.MyWishItemRow;
import iwish.server.features.wishlist.domain.WishItemStatus;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class JdbcWishlistRepositoriesTest {
    private Connection connection;
    private JdbcCatalogRepository catalogRepository;
    private JdbcWishItemRepository wishItemRepository;

    @BeforeEach
    void setUp() throws Exception {
        String dbName = "wishlistTest_" + UUID.randomUUID().toString().replace("-", "");
        connection = DriverManager.getConnection("jdbc:derby:memory:" + dbName + ";create=true");
        applySchema(connection);
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate(
                    "INSERT INTO users (username, email, password_hash, full_name) "
                    + "VALUES ('eslam', 'eslam@iwish.test', 'hash', 'Eslam Fathi')");
            statement.executeUpdate(
                    "INSERT INTO users (username, email, password_hash, full_name) "
                    + "VALUES ('mariam', 'mariam@iwish.test', 'hash', 'Mariam Farouk')");
            statement.executeUpdate(
                    "INSERT INTO CATEGORIES (NAME, DESCRIPTION) VALUES ('Electronics', 'Devices')");
        }
        catalogRepository = new JdbcCatalogRepository(() -> connection);
        wishItemRepository = new JdbcWishItemRepository(() -> connection);
    }

    @AfterEach
    void tearDown() throws Exception {
        if (connection != null) {
            connection.close();
        }
    }

    @Test
    void catalogCrudAndActiveFiltering() {
        int activeId = catalogRepository.insertProduct(
                1, "Headphones", "Noise cancelling", new BigDecimal("250.00"), "img1.png");
        int inactiveId = catalogRepository.insertProduct(
                1, "Old Camera", "Legacy", new BigDecimal("500.00"), "img2.png");

        assertTrue(catalogRepository.setActive(inactiveId, false));
        assertTrue(catalogRepository.updateProduct(
                activeId, 1, "Pro Headphones", "Updated", new BigDecimal("300.00"), "img1-v2.png"));

        List<ProductRow> active = catalogRepository.findAllActive();
        assertEquals(1, active.size());
        assertEquals("Pro Headphones", active.get(0).name());
        assertEquals(new BigDecimal("300.00"), active.get(0).price());
        assertEquals(2, catalogRepository.findAll().size());
        assertTrue(catalogRepository.findActiveById(activeId).isPresent());
        assertTrue(catalogRepository.findActiveById(inactiveId).isEmpty());
        assertEquals(1, catalogRepository.findAllCategories().size());
    }

    @Test
    void wishItemLifecycleDuplicateGuardAndContributionRules() throws SQLException {
        int prodA = catalogRepository.insertProduct(1, "Keyboard", "Mechanical", new BigDecimal("100.00"), null);
        int prodB = catalogRepository.insertProduct(1, "Mouse", "Wireless", new BigDecimal("50.00"), null);

        int wishA = wishItemRepository.insert(1, prodA, new BigDecimal("100.00"), 1, "Initial note");
        int wishB = wishItemRepository.insert(1, prodB, new BigDecimal("50.00"), 2, "Extra item");

        assertThrows(
                IllegalStateException.class,
                () -> wishItemRepository.insert(1, prodA, new BigDecimal("100.00"), 1, "Duplicate"));

        assertTrue(wishItemRepository.updateNote(wishA, 1, "Updated note"));
        List<MyWishItemRow> myItems = wishItemRepository.findByOwnerId(1);
        assertEquals(2, myItems.size());
        assertEquals("Updated note", myItems.get(0).note());
        assertEquals(1, wishItemRepository.findOwnerId(wishA).orElseThrow());

        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO CONTRIBUTIONS (WISH_ITEM_ID, CONTRIBUTOR_ID, AMOUNT) VALUES (?, ?, ?)")) {
            statement.setInt(1, wishA);
            statement.setInt(2, 2);
            statement.setBigDecimal(3, new BigDecimal("40.00"));
            statement.executeUpdate();
        }

        assertTrue(wishItemRepository.hasContributions(wishA));
        assertFalse(wishItemRepository.hasContributions(wishB));
        assertFalse(wishItemRepository.deleteIfNoContributions(wishA, 1));
        assertEquals(1, wishItemRepository.clearWithoutContributions(1));

        List<FriendWishItemRow> friendView = wishItemRepository.findByOwnerIdWithCollected(1);
        assertEquals(1, friendView.size());
        assertEquals(new BigDecimal("40.00"), friendView.get(0).collected());

        assertFalse(wishItemRepository.markBought(wishA));
        assertTrue(wishItemRepository.markFunded(wishA));
        assertTrue(wishItemRepository.markBought(wishA));
        assertEquals(WishItemStatus.BOUGHT, wishItemRepository.findById(wishA).orElseThrow().status());
    }

    private static void applySchema(Connection conn) throws IOException, SQLException {
        Path schemaPath = findSchemaPath();
        String raw = Files.readString(schemaPath);
        // Strip stray empty ");" on line 121 of shared schema.sql so Derby executes cleanly
        String cleaned = raw.replace(");\r\n);", ");").replace(");\n);", ");");
        for (String part : cleaned.split(";")) {
            String sql = part.trim();
            if (sql.isEmpty()) {
                continue;
            }
            try (Statement statement = conn.createStatement()) {
                statement.execute(sql);
            }
        }
    }

    private static Path findSchemaPath() {
        Path dir = Path.of("").toAbsolutePath();
        while (dir != null) {
            Path candidate = dir.resolve("server").resolve("src").resolve("main")
                    .resolve("resources").resolve("db").resolve("schema.sql");
            if (Files.exists(candidate)) {
                return candidate;
            }
            dir = dir.getParent();
        }
        throw new IllegalStateException("Could not locate server/src/main/resources/db/schema.sql");
    }
}
