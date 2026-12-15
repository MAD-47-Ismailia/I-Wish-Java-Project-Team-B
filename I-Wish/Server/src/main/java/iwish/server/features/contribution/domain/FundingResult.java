package iwish.server.features.contribution.domain;

public enum FundingResult {
    ADDED,

    FULLY_FUNDED,

    NOT_OPEN,

    EXCEEDS_REMAINING;

    public boolean accepted() {
        return this == ADDED || this == FULLY_FUNDED;
    }
}
