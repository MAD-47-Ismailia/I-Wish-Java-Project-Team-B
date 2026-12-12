package iwish.client.features.contribution.application;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class ContributionService {

    private final List<ContributionItem> items = new ArrayList<>();
    private final ContributionValidator validator = new ContributionValidator();

    public ContributionService() {
        this(List.of(
                new ContributionItem(7, "Wireless headphones", new BigDecimal("3500.00"), new BigDecimal("800.00")),
                new ContributionItem(8, "Leather notebook", new BigDecimal("450.00"), new BigDecimal("0.00")),
                new ContributionItem(9, "Smart watch", new BigDecimal("5200.00"), new BigDecimal("4700.00"))));
    }

    public ContributionService(List<ContributionItem> items) {
        this.items.addAll(items);
    }

    public synchronized List<ContributionItem> listItems() {
        return List.copyOf(items);
    }

    public synchronized List<ContributionItem> contribute(Map<Integer, BigDecimal> amounts) {
        if (amounts.isEmpty()) {
            throw new IllegalArgumentException(ContributionValidator.MSG_NOTHING_ENTERED);
        }
        for (Map.Entry<Integer, BigDecimal> entry : amounts.entrySet()) {
            ContributionItem item = find(entry.getKey());
            String error = validator.validateAmount(entry.getValue().toPlainString(), item.remaining());
            if (error != null) {
                throw new IllegalArgumentException(item.name() + ": " + error);
            }
        }
        for (Map.Entry<Integer, BigDecimal> entry : amounts.entrySet()) {
            ContributionItem item = find(entry.getKey());
            items.set(items.indexOf(item), new ContributionItem(item.wishItemId(), item.name(), item.price(),
                    item.collected().add(entry.getValue())));
        }
        return List.copyOf(items);
    }

    private ContributionItem find(int wishItemId) {
        for (ContributionItem item : items) {
            if (item.wishItemId() == wishItemId) {
                return item;
            }
        }
        throw new IllegalArgumentException("This item is no longer on the wish list.");
    }
}
