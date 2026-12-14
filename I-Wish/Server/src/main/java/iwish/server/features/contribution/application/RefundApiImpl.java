package iwish.server.features.contribution.application;

import iwish.server.features.contribution.api.RefundApi;
import iwish.server.features.contribution.domain.RefundRepository;
import iwish.server.features.contribution.domain.RefundRepository.ActiveItem;
import iwish.server.features.contribution.domain.UnitOfWork;
import iwish.server.features.notification.api.NotificationApi;
import java.util.List;
import java.util.Objects;

public final class RefundApiImpl implements RefundApi {
    private static final int NO_COMPLETION = 0;

    private final UnitOfWork unitOfWork;
    private final RefundRepository refunds;
    private final NotificationApi notifications;

    public RefundApiImpl(UnitOfWork unitOfWork, RefundRepository refunds, NotificationApi notifications) {
        this.unitOfWork = Objects.requireNonNull(unitOfWork, "unitOfWork");
        this.refunds = Objects.requireNonNull(refunds, "refunds");
        this.notifications = Objects.requireNonNull(notifications, "notifications");
    }

    @Override
    public int refundItem(int wishItemId) {
        return unitOfWork.inTransaction(() -> {
            String itemName = refunds.findItemName(wishItemId);
            List<Integer> contributorIds = refunds.findContributorIds(wishItemId);
            refunds.deleteGiftVideo(wishItemId);
            refunds.deleteAllContributions(wishItemId);
            for (Integer contributorId : contributorIds) {
                notifications.saveContributionRefunded(contributorId, NO_COMPLETION, itemName);
            }
            return contributorIds.size();
        });
    }

    @Override
    public int refundBetweenFriends(int userId, int otherUserId) {
        return unitOfWork.inTransaction(() ->
                refundContributor(userId, otherUserId) + refundContributor(otherUserId, userId));
    }

    private int refundContributor(int ownerId, int contributorId) {
        List<ActiveItem> items = refunds.findActiveItemsFundedBy(ownerId, contributorId);
        for (ActiveItem item : items) {
            refunds.deleteContributions(item.wishItemId(), contributorId);
            refunds.leaveSecretRoom(item.wishItemId(), contributorId);
            if (item.funded()) {
                refunds.deleteGiftVideo(item.wishItemId());
                refunds.deleteGiftCompletion(item.wishItemId());
                refunds.reopenIfFunded(item.wishItemId());
            }
            notifications.saveContributionRefunded(contributorId, NO_COMPLETION, item.itemName());
        }
        return items.size();
    }
}
