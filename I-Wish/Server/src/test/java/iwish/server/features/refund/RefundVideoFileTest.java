package iwish.server.features.refund;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import iwish.server.core.db.Database;
import iwish.server.core.db.TransactionRunner;
import iwish.server.core.net.SessionRegistry;
import iwish.server.features.contribution.ContributionModule;
import iwish.server.features.contribution.api.RefundApi;
import iwish.server.features.notification.NotificationModule;
import iwish.server.features.video.data.VideoFileCleaner;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.PreparedStatement;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class RefundVideoFileTest {
    private static final int MARIAM = 5;
    private static final int HEADPHONES = 1;

    @TempDir
    Path tempDir;

    private Database database;
    private TransactionRunner tx;
    private RefundApi refunds;
    private Path uploads;

    @BeforeEach
    void setUp() throws IOException {
        database = new Database(tempDir.resolve("refund-video-db"));
        database.initialize();
        tx = new TransactionRunner(database);
        uploads = Files.createDirectory(tempDir.resolve("uploads"));
        NotificationModule notifications = new NotificationModule(tx, new SessionRegistry());
        refunds = ContributionModule.refundApi(tx, notifications.getApi(), new VideoFileCleaner(uploads));
    }

    @AfterEach
    void tearDown() {
        database.shutdown();
    }

    @Test
    void refundingAnItemDeletesItsVideoFile() throws IOException {
        Path video = Files.writeString(uploads.resolve("gift.mp4"), "video");
        attachVideo(HEADPHONES, video);

        tx.inTransaction(() -> refunds.refundItem(HEADPHONES));

        assertFalse(Files.exists(video));
        assertEquals(0, countVideos());
    }

    @Test
    void videoFileSurvivesWhenTheTransactionRollsBack() throws IOException {
        Path video = Files.writeString(uploads.resolve("gift.mp4"), "video");
        attachVideo(HEADPHONES, video);

        assertThrows(IllegalStateException.class, () -> tx.inTransaction(() -> {
            refunds.refundItem(HEADPHONES);
            throw new IllegalStateException("fail after refund");
        }));

        assertTrue(Files.exists(video));
        assertEquals(1, countVideos());
    }

    @Test
    void filesOutsideTheUploadsFolderAreNeverDeleted() throws IOException {
        Path outside = Files.writeString(tempDir.resolve("outside.mp4"), "video");
        attachVideo(HEADPHONES, outside);

        tx.inTransaction(() -> refunds.refundItem(HEADPHONES));

        assertTrue(Files.exists(outside));
        assertEquals(0, countVideos());
    }

    @Test
    void missingFileDoesNotBreakTheRefund() {
        attachVideo(HEADPHONES, uploads.resolve("gone.mp4"));

        int refunded = tx.inTransaction(() -> refunds.refundItem(HEADPHONES));

        assertEquals(2, refunded);
        assertEquals(0, countVideos());
    }

    private void attachVideo(int wishItemId, Path file) {
        tx.withConnectionVoid(connection -> {
            try (PreparedStatement completion = connection.prepareStatement(
                    "INSERT INTO GIFT_COMPLETIONS (WISH_ITEM_ID) VALUES (?)")) {
                completion.setInt(1, wishItemId);
                completion.executeUpdate();
            }
            try (PreparedStatement video = connection.prepareStatement(
                    "INSERT INTO GIFT_VIDEOS (COMPLETION_ID, UPLOADED_BY, FILE_PATH, SIZE_BYTES) "
                            + "VALUES ((SELECT COMPLETION_ID FROM GIFT_COMPLETIONS WHERE WISH_ITEM_ID = ?), ?, ?, 5)")) {
                video.setInt(1, wishItemId);
                video.setInt(2, MARIAM);
                video.setString(3, file.toString());
                video.executeUpdate();
            }
        });
    }

    private long countVideos() {
        return tx.withConnection(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT COUNT(*) FROM GIFT_VIDEOS v JOIN GIFT_COMPLETIONS c ON c.COMPLETION_ID = v.COMPLETION_ID "
                            + "WHERE c.WISH_ITEM_ID = " + HEADPHONES);
                 java.sql.ResultSet row = statement.executeQuery()) {
                row.next();
                return row.getLong(1);
            }
        });
    }
}
