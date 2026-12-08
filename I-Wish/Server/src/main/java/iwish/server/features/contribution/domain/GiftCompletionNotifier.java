package iwish.server.features.contribution.domain;

import java.util.Set;

@FunctionalInterface
public interface GiftCompletionNotifier {
    void giftCompleted(int wishItemId, int ownerId, Set<Integer> contributorIds);
}
