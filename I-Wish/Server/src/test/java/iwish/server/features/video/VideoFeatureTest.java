package iwish.server.features.video;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.util.List;
import java.util.stream.Stream;

import iwish.common.protocol.ErrorCode;
import iwish.common.protocol.MessageType;
import iwish.common.protocol.Request;
import iwish.common.protocol.Response;
import iwish.common.video.DownloadVideoRequest;
import iwish.common.video.FinishVideoRequest;
import iwish.common.video.StartVideoRequest;
import iwish.common.video.VideoChunkData;
import iwish.common.video.VideoChunkRequest;
import iwish.server.ServerConfig;
import iwish.server.core.AppContext;
import iwish.server.core.db.Database;
import iwish.server.core.db.TransactionConnection;
import iwish.server.core.db.TransactionRunner;
import iwish.server.core.net.RequestDispatcher;
import iwish.server.core.net.SessionRegistry;
import iwish.server.features.contribution.application.ContributionApiImpl;
import iwish.server.features.contribution.data.JdbcContributionRepository;
import iwish.server.features.notification.NotificationModule;
import iwish.server.features.video.domain.UploadSession;
import iwish.server.features.wishlist.api.WishlistApi;
import iwish.server.features.wishlist.application.WishlistApiImpl;
import iwish.server.features.wishlist.data.JdbcWishItemRepository;
import iwish.server.features.wishlist.domain.WishItemStatus;
import java.io.ByteArrayOutputStream;
import java.io.Serializable;
import java.nio.file.Path;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.Arrays;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class VideoFeatureTest {

    @TempDir
    Path tempDir;

    private Database database;
    private TransactionRunner tx;
    private TransactionConnection connections;
    private RequestDispatcher dispatcher;
    private SessionRegistry sessions;
    private WishlistApi wishlistApi;
    private NotificationModule notificationModule;
    private VideoModule videoModule;

    @BeforeEach
    void setUp() {
        database = new Database(tempDir.resolve("video-test-db"));
        database.initialize();
        tx = new TransactionRunner(database);
        connections = new TransactionConnection(tx);
        sessions = new SessionRegistry();
        dispatcher = new RequestDispatcher();

        wishlistApi = new WishlistApiImpl(new JdbcWishItemRepository(connections));
        notificationModule = new NotificationModule(tx);
        videoModule = new VideoModule(
                tx,
                wishlistApi,
                new ContributionApiImpl(new JdbcContributionRepository(connections)),
                notificationModule.getApi(),
                tempDir.resolve("uploads"));
        videoModule.register(dispatcher);
    }

    @AfterEach
    void tearDown() {
        if (videoModule != null) {
            videoModule.shutdown();
        }
        database.shutdown();
    }

    @Test
    void multiChunkUploadFinishAndChunkedDownload_worksEndToEnd() throws Exception {
        markWishItemFunded(1);

        int totalSize = UploadSession.CHUNK_BYTES + 128;
        byte[] mp4 = createSampleMp4(totalSize);

        Response start = call(5, MessageType.VIDEO_START, new StartVideoRequest(1, totalSize));
        assertTrue(start.isSuccess(), String.valueOf(start));
        String uploadId = (String) start.getPayload();

        byte[] chunk0 = Arrays.copyOfRange(mp4, 0, UploadSession.CHUNK_BYTES);
        byte[] chunk1 = Arrays.copyOfRange(mp4, UploadSession.CHUNK_BYTES, totalSize);
        assertTrue(call(5, MessageType.VIDEO_CHUNK, new VideoChunkRequest(uploadId, 0, chunk0)).isSuccess());
        assertTrue(call(5, MessageType.VIDEO_CHUNK, new VideoChunkRequest(uploadId, 1, chunk1)).isSuccess());

        Response finish = call(5, MessageType.VIDEO_FINISH, new FinishVideoRequest(uploadId));
        assertTrue(finish.isSuccess(), String.valueOf(finish));
        int videoId = (Integer) finish.getPayload();
        assertTrue(videoId > 0);
        assertEquals(WishItemStatus.BOUGHT, tx.inTransaction(() -> wishlistApi.findStatus(1).orElseThrow()));

        Response dl0 = call(2, MessageType.VIDEO_DOWNLOAD, new DownloadVideoRequest(1));
        assertTrue(dl0.isSuccess(), String.valueOf(dl0));
        VideoChunkData part0 = (VideoChunkData) dl0.getPayload();
        assertEquals(videoId, part0.getVideoId());
        assertEquals(totalSize, part0.getTotalSizeBytes());
        assertEquals(0, part0.getChunkIndex());
        assertEquals(2, part0.getTotalChunks());

        Response dl1 = call(3, MessageType.VIDEO_DOWNLOAD, new DownloadVideoRequest(1, 1));
        assertTrue(dl1.isSuccess(), String.valueOf(dl1));
        VideoChunkData part1 = (VideoChunkData) dl1.getPayload();
        assertEquals(1, part1.getChunkIndex());

        ByteArrayOutputStream assembled = new ByteArrayOutputStream();
        assembled.write(part0.getData());
        assembled.write(part1.getData());
        assertArrayEquals(mp4, assembled.toByteArray());

        assertEquals(ErrorCode.VALIDATION_FAILED,
                call(4, MessageType.VIDEO_DOWNLOAD, new DownloadVideoRequest(1)).getError());
        assertEquals(ErrorCode.UPLOAD_INVALID,
                call(2, MessageType.VIDEO_DOWNLOAD, new DownloadVideoRequest(1, 2)).getError());
    }

    @Test
    void validationPermissionsAndInvalidMp4_mappedCorrectly() {
        assertEquals(ErrorCode.VIDEO_TOO_LARGE,
                call(5, MessageType.VIDEO_START, new StartVideoRequest(1, UploadSession.MAX_BYTES + 1)).getError());
        assertEquals(ErrorCode.ITEM_NOT_FUNDED,
                call(5, MessageType.VIDEO_START, new StartVideoRequest(1, 16)).getError());
        assertEquals(ErrorCode.NOT_FOUND,
                call(5, MessageType.VIDEO_START, new StartVideoRequest(9999, 16)).getError());

        markWishItemFunded(1);
        assertEquals(ErrorCode.VALIDATION_FAILED,
                call(4, MessageType.VIDEO_START, new StartVideoRequest(1, 16)).getError());

        String uploadId = (String) call(5, MessageType.VIDEO_START, new StartVideoRequest(1, 12)).getPayload();
        assertEquals(ErrorCode.UPLOAD_INVALID,
                call(5, MessageType.VIDEO_CHUNK, new VideoChunkRequest(uploadId, 1, new byte[] {1, 2})).getError());
        assertTrue(call(5, MessageType.VIDEO_CHUNK,
                new VideoChunkRequest(uploadId, 0, new byte[] {1, 2, 3, 4, 'a', 'b', 'c', 'd', 1, 2, 3, 4}))
                .isSuccess());
        assertEquals(ErrorCode.UPLOAD_INVALID,
                call(5, MessageType.VIDEO_FINISH, new FinishVideoRequest(uploadId)).getError());
    }

    @Test
    void malformedPayloads_returnValidationFailed() {
        assertEquals(ErrorCode.VALIDATION_FAILED, call(5, MessageType.VIDEO_START, "bad").getError());
        assertEquals(ErrorCode.VALIDATION_FAILED, call(5, MessageType.VIDEO_CHUNK, "bad").getError());
        assertEquals(ErrorCode.VALIDATION_FAILED, call(5, MessageType.VIDEO_FINISH, "bad").getError());
        assertEquals(ErrorCode.VALIDATION_FAILED, call(5, MessageType.VIDEO_DOWNLOAD, "bad").getError());
    }

    @Test
    void appContext_registersVideoHandlers() {
        AppContext context = new AppContext(new ServerConfig(0, tempDir.resolve("appctx")));
        context.initialize();
        try {
            SessionRegistry appSessions = context.getSessionRegistry();
            RequestDispatcher appDispatcher = context.getRequestDispatcher();
            Response response = appDispatcher.dispatch(
                    Request.of(MessageType.VIDEO_START, new StartVideoRequest(9999, 64)),
                    TestSessions.signedIn(5, appDispatcher, appSessions));
            assertEquals(ErrorCode.NOT_FOUND, response.getError());
        } finally {
            context.shutdown();
        }
    }

    @Test
    void completionId_startAndDownload_resolvesWishItemFromGiftCompletions() {
        markWishItemFunded(1);
        int completionId = tx.inTransaction(() -> {
            try (PreparedStatement ps = connections.get().prepareStatement(
                    "INSERT INTO GIFT_COMPLETIONS (WISH_ITEM_ID) VALUES (1)",
                    java.sql.Statement.RETURN_GENERATED_KEYS)) {
                ps.executeUpdate();
                try (java.sql.ResultSet keys = ps.getGeneratedKeys()) {
                    assertTrue(keys.next());
                    return keys.getInt(1);
                }
            } catch (SQLException ex) {
                throw new IllegalStateException(ex);
            }
        });

        byte[] mp4 = createSampleMp4(128);
        Response startResp = call(5, MessageType.VIDEO_START, StartVideoRequest.forCompletion(completionId, mp4.length));
        assertTrue(startResp.isSuccess(), String.valueOf(startResp));
        String uploadId = (String) startResp.getPayload();
        assertTrue(call(5, MessageType.VIDEO_CHUNK, new VideoChunkRequest(uploadId, 0, mp4)).isSuccess());
        assertTrue(call(5, MessageType.VIDEO_FINISH, new FinishVideoRequest(uploadId)).isSuccess());

        Response dlResp = call(2, MessageType.VIDEO_DOWNLOAD, DownloadVideoRequest.forCompletion(completionId, 0));
        assertTrue(dlResp.isSuccess(), String.valueOf(dlResp));
        assertArrayEquals(mp4, ((VideoChunkData) dlResp.getPayload()).getData());
    }

    @Test
    void repeatedStartsForSameUserAndItem_replaceSessionAndCleanTempFiles() throws Exception {
        markWishItemFunded(1);
        byte[] mp4 = createSampleMp4(64);
        byte[] partial = Arrays.copyOfRange(mp4, 0, 16);

        String firstUploadId = null;
        String latestUploadId = null;
        for (int i = 0; i < 22; i++) {
            Response start = call(5, MessageType.VIDEO_START, new StartVideoRequest(1, mp4.length));
            assertTrue(start.isSuccess(), String.valueOf(start));
            String uploadId = (String) start.getPayload();
            if (firstUploadId == null) {
                firstUploadId = uploadId;
            }
            latestUploadId = uploadId;
            assertTrue(call(5, MessageType.VIDEO_CHUNK, new VideoChunkRequest(uploadId, 0, partial)).isSuccess());
        }

        Path uploadsDir = tempDir.resolve("uploads");
        List<Path> partFiles;
        try (Stream<Path> walk = Files.list(uploadsDir)) {
            partFiles = walk.filter(path -> path.getFileName().toString().endsWith(".part")).toList();
        }
        assertEquals(List.of(uploadsDir.resolve(latestUploadId + ".part")), partFiles);
        assertEquals(ErrorCode.NOT_FOUND,
                call(5, MessageType.VIDEO_CHUNK, new VideoChunkRequest(firstUploadId, 1, new byte[] {1, 2})).getError());
        assertEquals(ErrorCode.NOT_FOUND,
                call(5, MessageType.VIDEO_FINISH, new FinishVideoRequest(firstUploadId)).getError());

        byte[] rest = Arrays.copyOfRange(mp4, 16, mp4.length);
        assertTrue(call(5, MessageType.VIDEO_CHUNK, new VideoChunkRequest(latestUploadId, 1, rest)).isSuccess());
        assertTrue(call(5, MessageType.VIDEO_FINISH, new FinishVideoRequest(latestUploadId)).isSuccess());
        try (Stream<Path> walk = Files.list(uploadsDir)) {
            assertEquals(0, walk.filter(path -> path.getFileName().toString().endsWith(".part")).count());
        }
    }

    private void markWishItemFunded(int wishItemId) {
        tx.inTransaction(() -> {
            try (PreparedStatement ps = connections.get()
                    .prepareStatement("UPDATE WISH_ITEMS SET STATUS = 'FUNDED' WHERE WISH_ITEM_ID = ?")) {
                ps.setInt(1, wishItemId);
                ps.executeUpdate();
                return null;
            } catch (SQLException ex) {
                throw new IllegalStateException(ex);
            }
        });
    }

    private static byte[] createSampleMp4(int length) {
        byte[] bytes = new byte[length];
        bytes[3] = 24;
        bytes[4] = 'f';
        bytes[5] = 't';
        bytes[6] = 'y';
        bytes[7] = 'p';
        bytes[8] = 'i';
        bytes[9] = 's';
        bytes[10] = 'o';
        bytes[11] = 'm';
        for (int i = 12; i < length; i++) {
            bytes[i] = (byte) (i % 127);
        }
        return bytes;
    }

    private Response call(int userId, MessageType type, Serializable payload) {
        return dispatcher.dispatch(Request.of(type, payload), TestSessions.signedIn(userId, dispatcher, sessions));
    }
}
