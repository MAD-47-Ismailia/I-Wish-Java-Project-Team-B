package iwish.server.features.contribution.application;

import iwish.server.features.contribution.domain.Contribution;
import iwish.server.features.contribution.domain.ContributionError;
import iwish.server.features.contribution.domain.ContributionException;
import iwish.server.features.contribution.domain.ContributionRepository;
import iwish.server.features.contribution.domain.FundingResult;
import iwish.server.features.contribution.domain.GiftCompletionNotifier;
import iwish.server.features.contribution.domain.UnitOfWork;
import iwish.server.features.contribution.domain.WishItemFunding;
import iwish.server.features.friends.api.FriendsApi;
import java.math.BigDecimal;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

public final class CreateContributionUseCase {
    private final UnitOfWork unitOfWork;
    private final FriendsApi friends;
    private final WishItemFunding wishItems;
    private final ContributionRepository contributions;
    private final GiftCompletionNotifier notifier;

    public CreateContributionUseCase(UnitOfWork unitOfWork,
                                     FriendsApi friends,
                                     WishItemFunding wishItems,
                                     ContributionRepository contributions,
                                     GiftCompletionNotifier notifier) {
        this.unitOfWork = Objects.requireNonNull(unitOfWork, "unitOfWork");
        this.friends = Objects.requireNonNull(friends, "friends");
        this.wishItems = Objects.requireNonNull(wishItems, "wishItems");
        this.contributions = Objects.requireNonNull(contributions, "contributions");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
    }

    public ContributionReceipt execute(CreateContributionCommand command) {
        BigDecimal amount = Contribution.validAmount(command.amount());
        return unitOfWork.inTransaction(() -> contribute(command.contributorId(), command.wishItemId(), amount));
    }

    private ContributionReceipt contribute(int contributorId, int wishItemId, BigDecimal amount) {
        int ownerId = wishItems.findOwnerId(wishItemId)
                .orElseThrow(() -> new ContributionException(ContributionError.ITEM_NOT_FOUND));
        if (ownerId == contributorId) {
            throw new ContributionException(ContributionError.OWN_ITEM);
        }
        if (!friends.areFriends(contributorId, ownerId)) {
            throw new ContributionException(ContributionError.NOT_FRIENDS);
        }
        FundingResult funding = wishItems.addToCollected(wishItemId, amount);
        rejectIfRefused(funding);
        Contribution saved = contributions.insert(Contribution.create(wishItemId, contributorId, amount));
        boolean fullyFunded = funding == FundingResult.FULLY_FUNDED;
        if (fullyFunded) {
            notifier.giftCompleted(wishItemId, ownerId, contributorsOf(wishItemId));
        }
        return new ContributionReceipt(saved.id(), wishItemId, saved.amount(), fullyFunded);
    }

    private static void rejectIfRefused(FundingResult funding) {
        if (funding == FundingResult.NOT_OPEN) {
            throw new ContributionException(ContributionError.ITEM_NOT_OPEN);
        }
        if (funding == FundingResult.EXCEEDS_REMAINING) {
            throw new ContributionException(ContributionError.EXCEEDS_REMAINING);
        }
    }

    private Set<Integer> contributorsOf(int wishItemId) {
        Set<Integer> ids = new LinkedHashSet<>();
        for (Contribution contribution : contributions.findAllByWishItemId(wishItemId)) {
            ids.add(contribution.contributorId());
        }
        return ids;
    }
}
