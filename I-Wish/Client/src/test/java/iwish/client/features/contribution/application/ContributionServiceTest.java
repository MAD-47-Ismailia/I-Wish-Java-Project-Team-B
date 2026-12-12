package iwish.client.features.contribution.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ContributionServiceTest {

    private ContributionService service() {
        return new ContributionService(List.of(
                new ContributionItem(1, "Lamp", new BigDecimal("300.00"), new BigDecimal("100.00")),
                new ContributionItem(2, "Book", new BigDecimal("200.00"), new BigDecimal("0.00"))));
    }

    @Test
    void contribute_severalItems_addsToCollected() {
        List<ContributionItem> items = service().contribute(
                Map.of(1, new BigDecimal("200.00"), 2, new BigDecimal("50")));
        assertTrue(items.get(0).isFunded());
        assertEquals(new BigDecimal("50.00"), items.get(1).collected());
    }

    @Test
    void contribute_oneAmountTooHigh_changesNothing() {
        ContributionService service = service();
        assertThrows(IllegalArgumentException.class,
                () -> service.contribute(Map.of(2, new BigDecimal("10"), 1, new BigDecimal("201"))));
        assertEquals(new BigDecimal("0.00"), service.listItems().get(1).collected());
    }

    @Test
    void contribute_emptyOrUnknownItem_throws() {
        ContributionService service = service();
        assertThrows(IllegalArgumentException.class, () -> service.contribute(Map.of()));
        assertThrows(IllegalArgumentException.class, () -> service.contribute(Map.of(99, BigDecimal.ONE)));
    }
}
