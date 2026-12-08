package iwish.server.features.contribution.api;

import java.util.Set;

public interface ContributionApi {
    boolean isContributor(int wishItemId, int userId);

    Set<Integer> listContributors(int wishItemId);
}
