package iwish.server.features.video.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import iwish.server.features.video.domain.VideoRepository.VideoRecord;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class JdbcVideoRepositoryTest {
    private Connection connection;
    private JdbcVideoRepository videoRepository;

    @BeforeEach
    void setUp() throws Exception {
        String dbName = "videoTest_" + UUID.randomUUID().toString().replace("-", "");
        connection = DriverManager.getConnection("jdbc:derby:memory:" + dbName + ";create=true");
        applySchema(connection);
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate(
                    "INSERT INTO users (username, email, password_hash, full_name) "
                    + "VALUES ('eslam', 'eslam@iwish.test', 'hash', 'Eslam Fathi')");
            statement.executeUpdate(
                    "INSERT INTO users (username, email, password_hash, full_name) "
                    + "VALUES ('mariam', 'mariam@iwish.test', 'hash', 'Mariam Farouk')");
            statement.executeUpdate("INSERT INTO CATEGORIES (NAME) VALUES ('Books')");
            statement.executeUpdate(
                    "INSERT INTO PRODUCTS (CATEGORY_ID, NAME, PRICE) VALUES (1, 'Clean Code', 200.00)");
            statement.executeUpdate(
                    "INSERT INTO wish_items (owner_id, product_id, target_price, status) "
                    + "VALUES (1, 1, 200.00, 'FUNDED')");
        }
        videoRepository = new JdbcVideoRepository(() -> connection);
    }

    @AfterEach
    void tearDown() throws Exception {
        if (connection != null) {
            connection.close();
        }
    }

    @Test
    void insertsAndLoadsGiftVideoCreatingCompletionIfMissing() {
        assertFalse(videoRepository.existsByWishItemId(1));

        int videoId = videoRepository.insert(1, 2, "uploads/gift-1.mp4", 1024);
        assertTrue(videoId > 0);
        assertTrue(videoRepository.existsByWishItemId(1));

        VideoRecord loaded = videoRepository.findByWishItemId(1).orElseThrow();
        assertEquals(videoId, loaded.videoId());
        assertEquals(1, loaded.wishItemId());
        assertEquals(2, loaded.uploadedBy());
        assertEquals("uploads/gift-1.mp4", loaded.filePath());
        assertEquals(1024, loaded.sizeBytes());
    }

    private static void applySchema(Connection conn) throws IOException, SQLException {
        Path schemaPath = findSchemaPath();
        String raw = Files.readString(schemaPath);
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
