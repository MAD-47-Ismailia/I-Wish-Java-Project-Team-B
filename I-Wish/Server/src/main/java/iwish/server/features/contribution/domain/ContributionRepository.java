package iwish.server.features.contribution.domain;

import java.util.List;

public interface ContributionRepository {
    Contribution insert(Contribution contribution);

    List<Contribution> findAllByWishItemId(int wishItemId);

    boolean existsByWishItemIdAndContributorId(int wishItemId, int contributorId);
}
