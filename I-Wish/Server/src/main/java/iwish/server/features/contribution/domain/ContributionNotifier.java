package iwish.server.features.contribution.domain;

import java.math.BigDecimal;

@FunctionalInterface
public interface ContributionNotifier {
    void contributionAdded(int recipientId, String contributorName, String ownerName,
                           String itemName, BigDecimal amount, BigDecimal remaining);
}
