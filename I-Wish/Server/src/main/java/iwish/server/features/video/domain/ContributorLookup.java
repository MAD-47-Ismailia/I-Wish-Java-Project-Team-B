package iwish.server.features.video.domain;

import java.util.List;

public interface ContributorLookup {
    boolean isContributor(int wishItemId, int userId);

    List<Integer> listContributors(int wishItemId);
}
