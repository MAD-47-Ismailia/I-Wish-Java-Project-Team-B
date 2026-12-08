package iwish.server.features.contribution.application;

import java.math.BigDecimal;

public final class ContributionReceipt {
    private final int contributionId;
    private final int wishItemId;
    private final BigDecimal amount;
    private final boolean itemFullyFunded;

    public ContributionReceipt(int contributionId, int wishItemId, BigDecimal amount, boolean itemFullyFunded) {
        this.contributionId = contributionId;
        this.wishItemId = wishItemId;
        this.amount = amount;
        this.itemFullyFunded = itemFullyFunded;
    }

    public int contributionId() {
        return contributionId;
    }

    public int wishItemId() {
        return wishItemId;
    }

    public BigDecimal amount() {
        return amount;
    }

    public boolean itemFullyFunded() {
        return itemFullyFunded;
    }
}
