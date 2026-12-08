package iwish.server.features.contribution.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.Objects;

public final class Contribution {
    private static final int SCALE = 2;

    private final Integer id;
    private final int wishItemId;
    private final int contributorId;
    private final BigDecimal amount;
    private final Instant createdAt;

    private Contribution(Integer id, int wishItemId, int contributorId, BigDecimal amount, Instant createdAt) {
        this.id = id;
        this.wishItemId = wishItemId;
        this.contributorId = contributorId;
        this.amount = Objects.requireNonNull(amount, "amount");
        this.createdAt = createdAt;
    }

    public static Contribution create(int wishItemId, int contributorId, BigDecimal amount) {
        return new Contribution(null, wishItemId, contributorId, validAmount(amount), null);
    }

    public static Contribution restore(int id, int wishItemId, int contributorId, BigDecimal amount, Instant createdAt) {
        return new Contribution(id, wishItemId, contributorId, amount, createdAt);
    }

    public Contribution withId(int newId) {
        return new Contribution(newId, wishItemId, contributorId, amount, createdAt);
    }

    public static BigDecimal validAmount(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0) {
            throw new ContributionException(ContributionError.INVALID_AMOUNT);
        }
        BigDecimal normalized = amount.stripTrailingZeros();
        if (normalized.scale() > SCALE) {
            throw new ContributionException(ContributionError.INVALID_AMOUNT);
        }
        return normalized.setScale(SCALE, RoundingMode.UNNECESSARY);
    }

    public Integer id() {
        return id;
    }

    public int wishItemId() {
        return wishItemId;
    }

    public int contributorId() {
        return contributorId;
    }

    public BigDecimal amount() {
        return amount;
    }

    public Instant createdAt() {
        return createdAt;
    }
}
