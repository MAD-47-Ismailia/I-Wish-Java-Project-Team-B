package iwish.server.features.contribution.domain;

import java.util.List;

public interface RefundRepository {
    String findItemName(int wishItemId);

    List<Integer> findContributorIds(int wishItemId);

    List<ActiveItem> findActiveItemsFundedBy(int ownerId, int contributorId);

    void deleteAllContributions(int wishItemId);

    void deleteContributions(int wishItemId, int contributorId);

    List<String> deleteGiftVideo(int wishItemId);

    void deleteGiftCompletion(int wishItemId);

    void reopenIfFunded(int wishItemId);

    void leaveSecretRoom(int wishItemId, int userId);

    record ActiveItem(int wishItemId, String itemName, boolean funded) {}
}
