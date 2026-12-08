package iwish.server.features.contribution.domain;

public class ContributionException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    private final ContributionError error;

    public ContributionException(ContributionError error) {
        super(error.message());
        this.error = error;
    }

    public ContributionError error() {
        return error;
    }
}
