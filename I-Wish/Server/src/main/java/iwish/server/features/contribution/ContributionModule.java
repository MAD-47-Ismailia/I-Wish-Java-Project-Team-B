package iwish.server.features.contribution;

import iwish.common.protocol.MessageType;
import iwish.server.core.db.TransactionConnection;
import iwish.server.core.db.TransactionRunner;
import iwish.server.core.net.RequestDispatcher;
import iwish.server.features.contribution.api.RefundApi;
import iwish.server.features.contribution.application.CreateContributionUseCase;
import iwish.server.features.contribution.application.RefundApiImpl;
import iwish.server.features.contribution.data.JdbcContributionRepository;
import iwish.server.features.contribution.data.JdbcGiftCompletionRepository;
import iwish.server.features.contribution.data.JdbcRefundRepository;
import iwish.server.features.contribution.data.JdbcWishItemFunding;
import iwish.server.features.contribution.handler.CreateContributionHandler;
import iwish.server.features.friends.api.FriendsApi;
import iwish.server.features.notification.api.NotificationApi;
import java.util.Objects;
import java.util.function.Consumer;

public final class ContributionModule {

    private final CreateContributionUseCase createContribution;

    public ContributionModule(TransactionRunner tx, FriendsApi friends, NotificationApi notifications) {
        Objects.requireNonNull(tx, "tx");
        Objects.requireNonNull(notifications, "notifications");
        TransactionConnection connections = new TransactionConnection(tx);
        this.createContribution = new CreateContributionUseCase(
                tx::inTransaction,
                friends,
                new JdbcWishItemFunding(connections),
                new JdbcContributionRepository(connections),
                new JdbcGiftCompletionRepository(connections),
                notifications::saveGiftCompleted,
                notifications::saveContributionAdded);
    }

    public static RefundApi refundApi(TransactionRunner tx, NotificationApi notifications) {
        return refundApi(tx, notifications, path -> { });
    }

    public static RefundApi refundApi(TransactionRunner tx, NotificationApi notifications,
                                      Consumer<String> videoFileCleanup) {
        Objects.requireNonNull(tx, "tx");
        Objects.requireNonNull(notifications, "notifications");
        Objects.requireNonNull(videoFileCleanup, "videoFileCleanup");
        return new RefundApiImpl(tx::inTransaction, new JdbcRefundRepository(new TransactionConnection(tx)),
                notifications, tx::afterCommit, videoFileCleanup);
    }

    public void register(RequestDispatcher dispatcher) {
        Objects.requireNonNull(dispatcher, "dispatcher");
        dispatcher.register(MessageType.CONTRIBUTION_CREATE, new CreateContributionHandler(createContribution));
    }
}
