package iwish.server.features.contribution.domain;

import java.math.BigDecimal;
import java.util.Optional;

public interface WishItemFunding {
    Optional<Integer> findOwnerId(int wishItemId);

    String findItemName(int wishItemId);

    FundingResult addToCollected(int wishItemId, BigDecimal amount);

    BigDecimal remaining(int wishItemId);

    String findUserName(int userId);
}
