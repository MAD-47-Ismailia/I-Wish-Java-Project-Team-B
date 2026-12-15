package iwish.client.features.contribution.presentation;

import iwish.client.core.navigation.BackgroundTask;
import iwish.client.core.navigation.NavigationAware;
import iwish.client.core.navigation.Navigator;
import iwish.client.core.navigation.Screen;
import iwish.client.core.presentation.Motion;
import iwish.client.features.contribution.application.ContributionItem;
import iwish.client.features.contribution.application.ContributionService;
import java.math.BigDecimal;
import java.util.Map;
import java.util.Objects;
import javafx.application.Platform;
import javafx.collections.ListChangeListener;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

public final class ContributeController implements NavigationAware<Integer> {

    private final Navigator navigator;
    private final ContributionService contributionService;
    private final ContributeState state = new ContributeState();
    private Integer focusItemId;

    @FXML
    private VBox itemsBox;

    @FXML
    private Label errorLabel;

    @FXML
    private Label infoLabel;

    @FXML
    private Button contributeButton;

    public ContributeController(Navigator navigator, ContributionService contributionService) {
        this.navigator = Objects.requireNonNull(navigator, "navigator");
        this.contributionService = Objects.requireNonNull(contributionService, "contributionService");
    }

    @FXML
    private void initialize() {
        errorLabel.textProperty().bind(state.errorProperty());
        infoLabel.textProperty().bind(state.infoProperty());
        contributeButton.disableProperty().bind(state.busyProperty());
        state.getLines().addListener((ListChangeListener<ContributeState.Line>) change -> renderLines());
        reload();
    }

    private void reload() {
        BackgroundTask.run("contribution-load", contributionService::listItems, state::setItems,
                error -> state.errorProperty().set("Could not load the wish list items."));
    }

    /** Opened from a friend's "Contribute" button: put that item first, highlighted, ready to type into. */
    @Override
    public void onNavigated(Integer wishItemId) {
        focusItemId = wishItemId;
        renderLines();
    }

    private void renderLines() {
        itemsBox.getChildren().clear();
        for (ContributeState.Line line : state.getLines()) {
            boolean focused = focusItemId != null && focusItemId == line.item().wishItemId();
            itemsBox.getChildren().add(focused ? 0 : itemsBox.getChildren().size(), lineRow(line, focused));
        }
        Motion.staggerIn(itemsBox.getChildren(), 45);
    }

    private VBox lineRow(ContributeState.Line line, boolean focused) {
        ContributionItem item = line.item();
        Label name = new Label(item.name());
        name.getStyleClass().add("contribution-item-name");
        Label money = new Label("EGP " + item.collected().toPlainString() + " of " + item.price().toPlainString()
                + "  ·  EGP " + item.remaining().toPlainString() + " left");
        money.getStyleClass().add("contribution-item-money");
        ProgressBar progress = new ProgressBar(0.0);
        progress.getStyleClass().add("contribution-progress");
        progress.setMaxWidth(Double.MAX_VALUE);
        Motion.animateProgress(progress, item.progress());

        TextField amountField = new TextField();
        amountField.setPromptText(item.isFunded() ? "Fully funded" : "Amount (EGP)");
        amountField.getStyleClass().add("field-input");
        amountField.setPrefWidth(160);
        amountField.setDisable(item.isFunded());
        amountField.textProperty().bindBidirectional(line.amountProperty());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox header = new HBox(12, new VBox(4, name, money), spacer, amountField);
        header.setAlignment(Pos.CENTER_LEFT);

        Label lineError = new Label();
        lineError.getStyleClass().add("error-text");
        lineError.textProperty().bind(line.errorProperty());

        VBox row = new VBox(8, header, progress, lineError);
        row.getStyleClass().add("contribution-item");
        if (focused) {
            row.getStyleClass().add("contribution-item-focus");
            Platform.runLater(amountField::requestFocus);
        }
        return row;
    }

    @FXML
    private void onContributeButtonClicked(ActionEvent event) {
        state.infoProperty().set("");
        Map<Integer, BigDecimal> amounts = state.collectAmounts();
        if (amounts == null) {
            return;
        }
        state.busyProperty().set(true);
        BackgroundTask.run("contribution-create", () -> contributionService.contribute(amounts),
                outcome -> {
                    state.busyProperty().set(false);
                    state.showOutcome(outcome);
                },
                failure -> {
                    state.busyProperty().set(false);
                    state.errorProperty().set(failure.getMessage());
                    reload();
                });
    }

    @FXML
    private void onBackButtonClicked(ActionEvent event) {
        if (!navigator.back()) {
            navigator.show(Screen.HOME);
        }
    }
}
