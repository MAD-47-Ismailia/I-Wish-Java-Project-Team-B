package iwish.server.features.wishlist.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import iwish.server.features.contribution.api.RefundApi;
import iwish.server.features.wishlist.api.WishlistApi.FundingOutcome;
import iwish.server.features.wishlist.data.JdbcCatalogRepository;
import iwish.server.features.wishlist.data.JdbcWishItemRepository;
import iwish.server.features.wishlist.domain.WishItemStatus;
import iwish.server.features.wishlist.domain.WishlistError;
import iwish.server.features.wishlist.domain.WishlistException;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class WishlistUseCasesTest {
    private Connection connection;
    private JdbcCatalogRepository catalogRepository;
    private JdbcWishItemRepository wishItemRepository;

    private ListCatalogUseCase listCatalog;
    private ManageCatalogUseCase manageCatalog;
    private ListMyWishlistUseCase listMyWishlist;
    private AddWishItemUseCase addWishItem;
    private UpdateWishItemUseCase updateWishItem;
    private RecordingRefunds refunds;
    private DeleteWishItemUseCase deleteWishItem;
    private ClearWishlistUseCase clearWishlist;
    private ListFriendWishlistUseCase listFriendWishlist;
    private WishlistApiImpl wishlistApi;

    @BeforeEach
    void setUp() throws Exception {
        String dbName = "wishlistUcTest_" + UUID.randomUUID().toString().replace("-", "");
        connection = DriverManager.getConnection("jdbc:derby:memory:" + dbName + ";create=true");
        applySchema(connection);
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate(
                    "INSERT INTO users (username, email, password_hash, full_name) "
                    + "VALUES ('eslam', 'eslam@iwish.test', 'hash', 'Eslam')");
            statement.executeUpdate(
                    "INSERT INTO users (username, email, password_hash, full_name) "
                    + "VALUES ('mariam', 'mariam@iwish.test', 'hash', 'Mariam')");
            statement.executeUpdate(
                    "INSERT INTO users (username, email, password_hash, full_name) "
                    + "VALUES ('stranger', 'stranger@iwish.test', 'hash', 'Stranger')");
            statement.executeUpdate("INSERT INTO CATEGORIES (NAME) VALUES ('Electronics')");
        }
        catalogRepository = new JdbcCatalogRepository(() -> connection);
        wishItemRepository = new JdbcWishItemRepository(() -> connection);

        listCatalog = new ListCatalogUseCase(catalogRepository);
        manageCatalog = new ManageCatalogUseCase(catalogRepository);
        listMyWishlist = new ListMyWishlistUseCase(wishItemRepository);
        addWishItem = new AddWishItemUseCase(catalogRepository, wishItemRepository);
        updateWishItem = new UpdateWishItemUseCase(wishItemRepository);
        refunds = new RecordingRefunds();
        deleteWishItem = new DeleteWishItemUseCase(wishItemRepository, refunds);
        clearWishlist = new ClearWishlistUseCase(wishItemRepository, refunds);
        listFriendWishlist = new ListFriendWishlistUseCase(
                (callerId, friendId) -> (callerId == 1 && friendId == 2) || (callerId == 2 && friendId == 1),
                wishItemRepository);
        wishlistApi = new WishlistApiImpl(wishItemRepository);
    }

    @AfterEach
    void tearDown() throws Exception {
        if (connection != null) {
            connection.close();
        }
    }

    @Test
    void catalogManagementAndWishlistCrud() {
        int activeProd = manageCatalog.addProduct(
                1, "  Watch ", "Smart watch", new BigDecimal("200.00"), null, "API", "ext-1", true);
        int hiddenProd = manageCatalog.addProduct(1, "Old TV", null, new BigDecimal("900.00"), null);
        manageCatalog.setActive(hiddenProd, false);
        manageCatalog.updateProduct(
                activeProd, 1, "Watch Pro", "OLED", new BigDecimal("220.00"), "img.png", "ADMIN", "ext-1");

        assertEquals(1, listCatalog.execute().size());
        assertEquals("ADMIN", listCatalog.execute().get(0).source());
        assertEquals("ext-1", listCatalog.execute().get(0).externalId());
        assertEquals(2, manageCatalog.listAll().size());

        int wishId = addWishItem.execute(1, activeProd, 1, "  For birthday ");
        assertEquals("Watch Pro", wishlistApi.findItemName(wishId).orElseThrow());
        assertEquals(1, listMyWishlist.execute(1).size());
        assertEquals(new BigDecimal("220.00"), listMyWishlist.execute(1).get(0).targetPrice());

        WishlistException dup = assertThrows(
                WishlistException.class,
                () -> addWishItem.execute(1, activeProd, 2, "dup"));
        assertEquals(WishlistError.DUPLICATE_WISH_ITEM, dup.error());

        WishlistException inactive = assertThrows(
                WishlistException.class,
                () -> addWishItem.execute(1, hiddenProd, 2, null));
        assertEquals(WishlistError.PRODUCT_NOT_FOUND, inactive.error());

        updateWishItem.execute(1, wishId, "Updated note");
        assertEquals("Updated note", listMyWishlist.execute(1).get(0).note());
        assertEquals(1, listMyWishlist.execute(1).get(0).priority());

        updateWishItem.execute(1, wishId, 5, "Low priority note");
        assertEquals(5, listMyWishlist.execute(1).get(0).priority());
        assertEquals("Low priority note", listMyWishlist.execute(1).get(0).note());

        WishlistException badPriority = assertThrows(
                WishlistException.class,
                () -> updateWishItem.execute(1, wishId, 0, "Invalid"));
        assertEquals(WishlistError.INVALID_INPUT, badPriority.error());

        deleteWishItem.execute(1, wishId);
        assertTrue(listMyWishlist.execute(1).isEmpty());
    }

    @Test
    void friendsVisibilityContributionProtectionAndFundingTransitions() throws SQLException {
        int prod1 = manageCatalog.addProduct(1, "Speaker", null, new BigDecimal("100.00"), null);
        int prod2 = manageCatalog.addProduct(1, "Lamp", null, new BigDecimal("50.00"), null);
        int wish1 = addWishItem.execute(1, prod1, 1, "Need this");
        int wish2 = addWishItem.execute(1, prod2, 2, "Optional");

        assertThrows(WishlistException.class, () -> listFriendWishlist.execute(1, 1));
        assertThrows(WishlistException.class, () -> listFriendWishlist.execute(3, 1));
        assertEquals(2, listFriendWishlist.execute(2, 1).size());

        assertEquals(FundingOutcome.ADDED, wishlistApi.addToCollected(wish1, new BigDecimal("40.00")));
        insertContribution(wish1, 2, new BigDecimal("40.00"));

        deleteWishItem.execute(1, wish2);
        assertEquals(List.of(wish2), refunds.refundedItems);
        assertEquals(1, listMyWishlist.execute(1).size());
        assertEquals(wish1, listMyWishlist.execute(1).get(0).wishItemId());

        assertEquals(FundingOutcome.EXCEEDS_REMAINING, wishlistApi.addToCollected(wish1, new BigDecimal("61.00")));
        assertEquals(FundingOutcome.FULLY_FUNDED, wishlistApi.addToCollected(wish1, new BigDecimal("60.00")));
        assertEquals(WishItemStatus.FUNDED, wishlistApi.findStatus(wish1).orElseThrow());
        assertEquals(FundingOutcome.NOT_OPEN, wishlistApi.addToCollected(wish1, new BigDecimal("1.00")));

        assertTrue(wishlistApi.markBought(wish1));
        assertFalse(wishlistApi.markBought(wish1));
        assertEquals(WishItemStatus.BOUGHT, wishlistApi.findStatus(wish1).orElseThrow());

        WishlistException lockedDelete = assertThrows(
                WishlistException.class,
                () -> deleteWishItem.execute(1, wish1));
        assertEquals(WishlistError.ITEM_BOUGHT, lockedDelete.error());
        assertEquals(0, clearWishlist.execute(1));
        assertEquals(List.of(wish2), refunds.refundedItems);
        assertEquals(1, listMyWishlist.execute(1).size());
    }

    private static final class RecordingRefunds implements RefundApi {
        private final List<Integer> refundedItems = new ArrayList<>();

        @Override
        public int refundItem(int wishItemId) {
            refundedItems.add(wishItemId);
            return 0;
        }

        @Override
        public int refundBetweenFriends(int userId, int otherUserId) {
            return 0;
        }
    }

    private void insertContribution(int wishItemId, int contributorId, BigDecimal amount) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO CONTRIBUTIONS (WISH_ITEM_ID, CONTRIBUTOR_ID, AMOUNT) VALUES (?, ?, ?)")) {
            statement.setInt(1, wishItemId);
            statement.setInt(2, contributorId);
            statement.setBigDecimal(3, amount);
            statement.executeUpdate();
        }
    }

    private static void applySchema(Connection conn) throws IOException, SQLException {
        Path dir = Path.of("").toAbsolutePath();
        Path schemaPath = null;
        while (dir != null) {
            Path candidate = dir.resolve("server").resolve("src").resolve("main")
                    .resolve("resources").resolve("db").resolve("schema.sql");
            if (Files.exists(candidate)) {
                schemaPath = candidate;
                break;
            }
            dir = dir.getParent();
        }
        String raw = Files.readString(schemaPath);
        String cleaned = raw.replace(");\r\n);", ");").replace(");\n);", ");");
        for (String part : cleaned.split(";")) {
            String sql = part.trim();
            if (!sql.isEmpty()) {
                try (Statement statement = conn.createStatement()) {
                    statement.execute(sql);
                }
            }
        }
    }
}
