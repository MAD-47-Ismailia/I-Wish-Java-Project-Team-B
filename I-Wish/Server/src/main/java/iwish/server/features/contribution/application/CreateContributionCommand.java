package iwish.server.features.contribution.application;

import java.math.BigDecimal;

public final class CreateContributionCommand {
    private final int contributorId;
    private final int wishItemId;
    private final BigDecimal amount;

    public CreateContributionCommand(int contributorId, int wishItemId, BigDecimal amount) {
        this.contributorId = contributorId;
        this.wishItemId = wishItemId;
        this.amount = amount;
    }

    public int contributorId() {
        return contributorId;
    }

    public int wishItemId() {
        return wishItemId;
    }

    public BigDecimal amount() {
        return amount;
    }
}
