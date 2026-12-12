package iwish.client.features.contribution.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class ContributionValidatorTest {

    private static final BigDecimal REMAINING = new BigDecimal("500.00");

    private final ContributionValidator validator = new ContributionValidator();

    @Test
    void validateAmount_notANumber_returnsNumberError() {
        assertEquals(ContributionValidator.MSG_NOT_A_NUMBER, validator.validateAmount(null, REMAINING));
        assertEquals(ContributionValidator.MSG_NOT_A_NUMBER, validator.validateAmount("  ", REMAINING));
        assertEquals(ContributionValidator.MSG_NOT_A_NUMBER, validator.validateAmount("12,5", REMAINING));
        assertEquals(ContributionValidator.MSG_NOT_A_NUMBER, validator.validateAmount("abc", REMAINING));
    }

    @Test
    void validateAmount_zeroOrNegative_returnsPositiveError() {
        assertEquals(ContributionValidator.MSG_NOT_POSITIVE, validator.validateAmount("0", REMAINING));
        assertEquals(ContributionValidator.MSG_NOT_POSITIVE, validator.validateAmount("0.00", REMAINING));
        assertEquals(ContributionValidator.MSG_NOT_POSITIVE, validator.validateAmount("-5", REMAINING));
    }

    @Test
    void validateAmount_moreThanTwoDecimals_returnsDecimalsError() {
        assertEquals(ContributionValidator.MSG_TOO_MANY_DECIMALS, validator.validateAmount("10.555", REMAINING));
        assertNull(validator.validateAmount("10.50", REMAINING));
        assertNull(validator.validateAmount("10.500", REMAINING));
    }

    @Test
    void validateAmount_aboveRemaining_returnsRemainingError() {
        assertEquals(String.format(ContributionValidator.MSG_ABOVE_REMAINING, "500.00"),
                validator.validateAmount("500.01", REMAINING));
        assertNull(validator.validateAmount("500", REMAINING));
        assertNull(validator.validateAmount(" 0.01 ", REMAINING));
    }

    @Test
    void parse_blankOrInvalid_returnsNull() {
        assertNull(validator.parse(""));
        assertNull(validator.parse("1e"));
        assertEquals(new BigDecimal("99.50"), validator.parse(" 99.50 "));
    }
}
