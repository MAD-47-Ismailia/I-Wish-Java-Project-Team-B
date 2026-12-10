package iwish.server.features.contribution.domain;

public enum ContributionError {
    INVALID_AMOUNT("The amount must be positive, with at most two decimal places."),
    ITEM_NOT_FOUND("That wish item does not exist."),
    OWN_ITEM("You cannot contribute to your own wish item."),
    NOT_FRIENDS("You can only contribute to a friend's wish item."),
    ITEM_NOT_OPEN("This wish item is no longer collecting contributions."),
    EXCEEDS_REMAINING("The amount is more than what is left to collect.");

    private final String message;

    ContributionError(String message) {
        this.message = message;
    }

    public String message() {
        return message;
    }
}
