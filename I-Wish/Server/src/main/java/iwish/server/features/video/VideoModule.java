package iwish.server.features.video;

import iwish.common.protocol.MessageType;
import iwish.server.core.db.TransactionConnection;
import iwish.server.core.db.TransactionRunner;
import iwish.server.core.net.RequestDispatcher;
import iwish.server.features.contribution.api.ContributionApi;
import iwish.server.features.notification.api.NotificationApi;
import iwish.server.features.video.application.DownloadVideoUseCase;
import iwish.server.features.video.application.FinishVideoUseCase;
import iwish.server.features.video.application.StartVideoUseCase;
import iwish.server.features.video.application.UploadVideoChunkUseCase;
import iwish.server.features.video.data.FileVideoStorage;
import iwish.server.features.video.data.InMemoryUploadSessionStore;
import iwish.server.features.video.data.JdbcVideoRepository;
import iwish.server.features.video.domain.ContributorLookup;
import iwish.server.features.video.domain.UploadSessionStore;
import iwish.server.features.video.domain.VideoRepository;
import iwish.server.features.video.domain.VideoStorage;
import iwish.server.features.video.domain.VideoTransactionRunner;
import iwish.server.features.video.handler.DownloadVideoHandler;
import iwish.server.features.video.handler.FinishVideoHandler;
import iwish.server.features.video.handler.StartVideoHandler;
import iwish.server.features.video.handler.VideoChunkHandler;
import iwish.server.features.wishlist.api.WishlistApi;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class VideoModule {
    private final StartVideoUseCase startVideo;
    private final UploadVideoChunkUseCase uploadChunk;
    private final FinishVideoUseCase finishVideo;
    private final DownloadVideoUseCase downloadVideo;

    public VideoModule(
            TransactionRunner tx,
            WishlistApi wishlistApi,
            ContributionApi contributionApi,
            NotificationApi notificationApi,
            Path uploadsDirectory) {
        Objects.requireNonNull(tx, "tx");
        Objects.requireNonNull(wishlistApi, "wishlistApi");
        Objects.requireNonNull(contributionApi, "contributionApi");
        Objects.requireNonNull(notificationApi, "notificationApi");
        Objects.requireNonNull(uploadsDirectory, "uploadsDirectory");

        VideoStorage storage = createStorage(uploadsDirectory);
        VideoRepository videoRepository = new JdbcVideoRepository(new TransactionConnection(tx));
        UploadSessionStore sessionStore = new InMemoryUploadSessionStore();
        VideoTransactionRunner videoTx = tx::inTransaction;
        ContributorLookup contributorLookup = new ContributionApiLookup(contributionApi);

        this.startVideo = new StartVideoUseCase(wishlistApi, contributorLookup, videoRepository, sessionStore, videoTx);
        this.uploadChunk = new UploadVideoChunkUseCase(sessionStore, storage);
        this.finishVideo = new FinishVideoUseCase(
                sessionStore, storage, wishlistApi, videoRepository, notificationApi::saveGiftReceived, videoTx);
        this.downloadVideo = new DownloadVideoUseCase(videoRepository, wishlistApi, contributorLookup, storage, videoTx);
    }

    public void register(RequestDispatcher dispatcher) {
        Objects.requireNonNull(dispatcher, "dispatcher");
        dispatcher.register(MessageType.VIDEO_START, new StartVideoHandler(startVideo));
        dispatcher.register(MessageType.VIDEO_CHUNK, new VideoChunkHandler(uploadChunk));
        dispatcher.register(MessageType.VIDEO_FINISH, new FinishVideoHandler(finishVideo));
        dispatcher.register(MessageType.VIDEO_DOWNLOAD, new DownloadVideoHandler(downloadVideo));
    }

    private static VideoStorage createStorage(Path uploadsDirectory) {
        try {
            return new FileVideoStorage(uploadsDirectory);
        } catch (IOException ex) {
            throw new UncheckedIOException("Failed to initialize video storage", ex);
        }
    }

    private static final class ContributionApiLookup implements ContributorLookup {
        private final ContributionApi contributionApi;

        private ContributionApiLookup(ContributionApi contributionApi) {
            this.contributionApi = contributionApi;
        }

        @Override
        public boolean isContributor(int wishItemId, int userId) {
            return contributionApi.isContributor(wishItemId, userId);
        }

        @Override
        public List<Integer> listContributors(int wishItemId) {
            return new ArrayList<>(contributionApi.listContributors(wishItemId));
        }
    }
}
