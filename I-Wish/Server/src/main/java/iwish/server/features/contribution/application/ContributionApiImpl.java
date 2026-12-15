package iwish.server.features.contribution.application;

import iwish.server.features.contribution.api.ContributionApi;
import iwish.server.features.contribution.domain.Contribution;
import iwish.server.features.contribution.domain.ContributionRepository;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

public final class ContributionApiImpl implements ContributionApi {
    private final ContributionRepository contributions;

    public ContributionApiImpl(ContributionRepository contributions) {
        this.contributions = Objects.requireNonNull(contributions, "contributions");
    }

    @Override
    public boolean isContributor(int wishItemId, int userId) {
        return contributions.existsByWishItemIdAndContributorId(wishItemId, userId);
    }

    @Override
    public Set<Integer> listContributors(int wishItemId) {
        Set<Integer> contributorIds = contributions.findAllByWishItemId(wishItemId).stream()
                .map(Contribution::contributorId)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        return Collections.unmodifiableSet(contributorIds);
    }
}
