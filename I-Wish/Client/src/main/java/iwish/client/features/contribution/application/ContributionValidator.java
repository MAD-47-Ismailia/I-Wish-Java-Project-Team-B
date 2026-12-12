package iwish.client.features.contribution.application;

import java.math.BigDecimal;

public final class ContributionValidator {

    public static final String MSG_NOT_A_NUMBER = "Enter a number, for example 150 or 99.50.";
    public static final String MSG_NOT_POSITIVE = "The amount must be more than 0.";
    public static final String MSG_TOO_MANY_DECIMALS = "Use at most 2 decimal places.";
    public static final String MSG_ABOVE_REMAINING = "The amount is more than what is left (EGP %s).";
    public static final String MSG_NOTHING_ENTERED = "Enter an amount for at least one item.";

    public BigDecimal parse(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        try {
            return new BigDecimal(text.strip());
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    public String validateAmount(String text, BigDecimal remaining) {
        BigDecimal amount = parse(text);
        if (amount == null) {
            return MSG_NOT_A_NUMBER;
        }
        if (amount.signum() <= 0) {
            return MSG_NOT_POSITIVE;
        }
        if (amount.stripTrailingZeros().scale() > 2) {
            return MSG_TOO_MANY_DECIMALS;
        }
        if (amount.compareTo(remaining) > 0) {
            return String.format(MSG_ABOVE_REMAINING, remaining.toPlainString());
        }
        return null;
    }
}
