package iwish.client.features.contribution.presentation;

import iwish.client.features.contribution.application.ContributionItem;
import iwish.client.features.contribution.application.ContributionService;
import iwish.client.features.contribution.application.ContributionValidator;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

public final class ContributeState {

    private final ContributionValidator validator = new ContributionValidator();
    private final ObservableList<Line> lines = FXCollections.observableArrayList();
    private final StringProperty error = new SimpleStringProperty("");
    private final StringProperty info = new SimpleStringProperty("");
    private final BooleanProperty busy = new SimpleBooleanProperty(false);

    public void setItems(List<ContributionItem> items) {
        lines.setAll(items.stream().map(Line::new).toList());
    }

    public Map<Integer, BigDecimal> collectAmounts() {
        Map<Integer, BigDecimal> amounts = new LinkedHashMap<>();
        boolean valid = true;
        for (Line line : lines) {
            line.error.set("");
            String text = line.amount.get();
            if (text == null || text.isBlank()) {
                continue;
            }
            String lineError = validator.validateAmount(text, line.item.remaining());
            if (lineError != null) {
                line.error.set(lineError);
                valid = false;
            } else {
                amounts.put(line.item.wishItemId(), validator.parse(text));
            }
        }
        if (!valid) {
            error.set("Fix the highlighted amounts.");
            return null;
        }
        if (amounts.isEmpty()) {
            error.set(ContributionValidator.MSG_NOTHING_ENTERED);
            return null;
        }
        error.set("");
        return amounts;
    }

    public void showOutcome(ContributionService.Outcome outcome) {
        setItems(outcome.items());
        info.set("");
        error.set("");
        boolean paidSome = outcome.paid().signum() > 0;
        if (outcome.problems().isEmpty()) {
            info.set("Thank you! You contributed EGP " + outcome.paid().toPlainString() + ".");
            return;
        }
        String lead = paidSome
                ? "EGP " + outcome.paid().toPlainString() + " went through, but not everything:"
                : "Your contribution did not go through:";
        error.set(lead + "\n• " + String.join("\n• ", outcome.problems()));
    }

    public ObservableList<Line> getLines() {
        return lines;
    }

    public StringProperty errorProperty() {
        return error;
    }

    public StringProperty infoProperty() {
        return info;
    }

    public BooleanProperty busyProperty() {
        return busy;
    }

    public static final class Line {

        private final ContributionItem item;
        private final StringProperty amount = new SimpleStringProperty("");
        private final StringProperty error = new SimpleStringProperty("");

        Line(ContributionItem item) {
            this.item = item;
        }

        public ContributionItem item() {
            return item;
        }

        public StringProperty amountProperty() {
            return amount;
        }

        public StringProperty errorProperty() {
            return error;
        }
    }
}
