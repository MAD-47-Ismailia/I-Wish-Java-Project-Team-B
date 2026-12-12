package iwish.client.features.contribution.presentation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import iwish.client.features.contribution.application.ContributionItem;
import iwish.client.features.contribution.application.ContributionValidator;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ContributeStateTest {

    private ContributeState state() {
        ContributeState state = new ContributeState();
        state.setItems(List.of(
                new ContributionItem(1, "Lamp", new BigDecimal("300.00"), new BigDecimal("100.00")),
                new ContributionItem(2, "Book", new BigDecimal("200.00"), new BigDecimal("0.00"))));
        return state;
    }

    @Test
    void collectAmounts_blankLinesSkipped_returnsFilledOnly() {
        ContributeState state = state();
        state.getLines().get(1).amountProperty().set("75.5");
        assertEquals(Map.of(2, new BigDecimal("75.5")), state.collectAmounts());
        assertEquals("", state.errorProperty().get());
    }

    @Test
    void collectAmounts_nothingEntered_returnsNullWithError() {
        ContributeState state = state();
        assertNull(state.collectAmounts());
        assertEquals(ContributionValidator.MSG_NOTHING_ENTERED, state.errorProperty().get());
    }

    @Test
    void collectAmounts_invalidLine_marksThatLine() {
        ContributeState state = state();
        state.getLines().get(0).amountProperty().set("250");
        state.getLines().get(1).amountProperty().set("20");
        assertNull(state.collectAmounts());
        assertEquals(String.format(ContributionValidator.MSG_ABOVE_REMAINING, "200.00"),
                state.getLines().get(0).errorProperty().get());
        assertEquals("", state.getLines().get(1).errorProperty().get());
    }
}
