package iwish.client.features.contribution.application;

import java.math.BigDecimal;

public record ContributionItem(int wishItemId, String name, BigDecimal price, BigDecimal collected) {

    public BigDecimal remaining() {
        return price.subtract(collected).max(BigDecimal.ZERO);
    }

    public boolean isFunded() {
        return remaining().signum() == 0;
    }

    public double progress() {
        return price.signum() == 0 ? 1.0 : collected.doubleValue() / price.doubleValue();
    }
}
