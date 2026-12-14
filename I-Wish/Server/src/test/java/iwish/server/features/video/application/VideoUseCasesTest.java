package iwish.server.features.video.application;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import iwish.server.features.video.application.DownloadVideoUseCase.DownloadedVideo;
import iwish.server.features.video.data.FileVideoStorage;
import iwish.server.features.video.data.InMemoryUploadSessionStore;
import iwish.server.features.video.data.JdbcVideoRepository;
import iwish.server.features.video.domain.ContributorLookup;
import iwish.server.features.video.domain.VideoError;
import iwish.server.features.video.domain.VideoException;
import iwish.server.features.video.domain.VideoTransactionRunner;
import iwish.server.features.wishlist.application.WishlistApiImpl;
import iwish.server.features.wishlist.data.JdbcWishItemRepository;
import iwish.server.features.wishlist.domain.WishItemStatus;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class VideoUseCasesTest {
    @TempDir
    Path uploadsDir;

    private Connection connection;
    private WishlistApiImpl wishlistApi;
    private JdbcVideoRepository videoRepo;
    private FileVideoStorage storage;
    private ContributorLookup contributors;
    private StartVideoUseCase startVideo;
    private UploadVideoChunkUseCase uploadChunk;
    private FinishVideoUseCase finishVideo;
    private DownloadVideoUseCase downloadVideo;
    private AtomicInteger notifiedRecipient;
    private AtomicInteger notifiedCompletionId;
    private AtomicReference<String> notifiedItemName;

    @BeforeEach
    void setUp() throws Exception {
        String dbName = "videoUcTest_" + UUID.randomUUID().toString().replace("-", "");
        connection = DriverManager.getConnection("jdbc:derby:memory:" + dbName + ";create=true");
        applySchema(connection);
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate(
                    "INSERT INTO users (username, email, password_hash, full_name) "
                    + "VALUES ('owner', 'owner@iwish.test', 'hash', 'Owner')");
            statement.executeUpdate(
                    "INSERT INTO users (username, email, password_hash, full_name) "
                    + "VALUES ('friend', 'friend@iwish.test', 'hash', 'Contributor')");
            statement.executeUpdate(
                    "INSERT INTO users (username, email, password_hash, full_name) "
                    + "VALUES ('other', 'other@iwish.test', 'hash', 'NonContributor')");
            statement.executeUpdate("INSERT INTO CATEGORIES (NAME) VALUES ('Gadgets')");
            statement.executeUpdate(
                    "INSERT INTO PRODUCTS (CATEGORY_ID, NAME, PRICE) VALUES (1, 'Watch', 500.00)");
            statement.executeUpdate(
                    "INSERT INTO wish_items (owner_id, product_id, target_price, status) "
                    + "VALUES (1, 1, 500.00, 'FUNDED')");
            statement.executeUpdate(
                    "INSERT INTO wish_items (owner_id, product_id, target_price, status) "
                    + "VALUES (3, 1, 500.00, 'OPEN')");
        }

        JdbcWishItemRepository wishRepo = new JdbcWishItemRepository(() -> connection);
        wishlistApi = new WishlistApiImpl(wishRepo);
        videoRepo = new JdbcVideoRepository(() -> connection);
        storage = new FileVideoStorage(uploadsDir);
        InMemoryUploadSessionStore sessionStore = new InMemoryUploadSessionStore(
                Clock.systemUTC(),
                InMemoryUploadSessionStore.DEFAULT_IDLE_TIMEOUT,
                session -> {
                    try {
                        storage.deleteTemp(session.getUploadId());
                    } catch (IOException ignored) {
                    }
                });

        contributors = new ContributorLookup() {
            @Override
            public boolean isContributor(int wishItemId, int userId) {
                return wishItemId == 1 && userId == 2;
            }

            @Override
            public List<Integer> listContributors(int wishItemId) {
                return wishItemId == 1 ? List.of(2) : List.of();
            }
        };

        notifiedRecipient = new AtomicInteger();
        notifiedCompletionId = new AtomicInteger();
        notifiedItemName = new AtomicReference<>();

        startVideo = new StartVideoUseCase(wishlistApi, contributors, videoRepo, sessionStore);
        uploadChunk = new UploadVideoChunkUseCase(sessionStore, storage);
        finishVideo = new FinishVideoUseCase(
                sessionStore,
                storage,
                wishlistApi,
                videoRepo,
                (recipientId, completionId, itemName) -> {
                    notifiedRecipient.set(recipientId);
                    notifiedCompletionId.set(completionId);
                    notifiedItemName.set(itemName);
                },
                new VideoTransactionRunner() {
                    @Override
                    public <T> T inTransaction(Supplier<T> work) {
                        return work.get();
                    }
                });
        downloadVideo = new DownloadVideoUseCase(videoRepo, wishlistApi, contributors, storage);
    }

    @AfterEach
    void tearDown() throws Exception {
        if (connection != null) {
            connection.close();
        }
    }

    @Test
    void fullVideoUploadMarkBoughtNotifyAndAuthorizedDownload() {
        assertEquals(VideoError.ITEM_NOT_FUNDED,
                assertThrows(VideoException.class, () -> startVideo.execute(2, 2, 16)).error());
        assertEquals(VideoError.NOT_ALLOWED,
                assertThrows(VideoException.class, () -> startVideo.execute(3, 1, 16)).error());

        byte[] chunk0 = new byte[] {0, 0, 0, 24, 'f', 't', 'y', 'p'};
        byte[] chunk1 = new byte[] {'i', 's', 'o', 'm', 9, 8, 7, 6};

        String uploadId = startVideo.execute(2, 1, chunk0.length + chunk1.length);
        uploadChunk.execute(2, uploadId, 0, chunk0);
        uploadChunk.execute(2, uploadId, 1, chunk1);

        int videoId = finishVideo.execute(2, uploadId);
        assertTrue(videoId > 0);
        assertEquals(WishItemStatus.BOUGHT, wishlistApi.findStatus(1).orElseThrow());
        assertEquals(1, notifiedRecipient.get());
        assertTrue(notifiedCompletionId.get() > 0);
        assertEquals("Watch", notifiedItemName.get());

        DownloadedVideo byOwner = downloadVideo.execute(1, 1);
        DownloadedVideo byContributor = downloadVideo.execute(2, 1);
        assertEquals(16, byOwner.sizeBytes());
        assertArrayEquals(byOwner.content(), byContributor.content());

        assertEquals(VideoError.NOT_ALLOWED,
                assertThrows(VideoException.class, () -> downloadVideo.execute(3, 1)).error());
        assertEquals(VideoError.ITEM_NOT_FUNDED,
                assertThrows(VideoException.class, () -> startVideo.execute(2, 1, 16)).error());
    }

    @Test
    void expiredOrSupersededUploadDeletesTempFileAndRejectsChunks() {
        final Instant[] now = {Instant.parse("2026-12-14T18:00:00Z")};
        Clock testClock = new Clock() {
            @Override
            public ZoneId getZone() {
                return ZoneId.of("UTC");
            }

            @Override
            public Clock withZone(ZoneId zone) {
                return this;
            }

            @Override
            public Instant instant() {
                return now[0];
            }
        };
        InMemoryUploadSessionStore expiringStore = new InMemoryUploadSessionStore(
                testClock,
                Duration.ofMinutes(5),
                session -> {
                    try {
                        storage.deleteTemp(session.getUploadId());
                    } catch (IOException ignored) {
                    }
                });
        StartVideoUseCase timedStart = new StartVideoUseCase(wishlistApi, contributors, videoRepo, expiringStore);
        UploadVideoChunkUseCase timedChunk = new UploadVideoChunkUseCase(expiringStore, storage);

        String first = timedStart.execute(2, 1, 16);
        timedChunk.execute(2, first, 0, new byte[] {0, 0, 0, 24, 'f', 't', 'y', 'p'});
        assertTrue(Files.exists(uploadsDir.resolve(first + ".part")));

        now[0] = now[0].plus(Duration.ofMinutes(6));
        assertEquals(VideoError.UPLOAD_NOT_FOUND,
                assertThrows(VideoException.class, () -> timedChunk.execute(2, first, 1, new byte[] {1, 2})).error());
        assertTrue(Files.notExists(uploadsDir.resolve(first + ".part")));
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
