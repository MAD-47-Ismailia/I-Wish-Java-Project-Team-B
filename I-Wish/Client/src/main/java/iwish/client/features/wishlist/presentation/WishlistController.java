package iwish.client.features.wishlist.presentation;

import iwish.client.core.navigation.BackgroundTask;
import iwish.client.core.navigation.Navigator;
import iwish.client.core.navigation.Screen;
import iwish.client.core.navigation.VideoScreenArgs;
import iwish.client.core.presentation.Motion;
import iwish.client.core.presentation.ResponsiveLayout;
import iwish.client.features.wishlist.application.WishlistService;
import iwish.common.wishlist.MyWishItem;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.Callable;
import javafx.beans.binding.Bindings;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

public final class WishlistController {

    private final Navigator navigator;
    private final WishlistService wishlistService;
    private final MyWishlistState state = new MyWishlistState();

    @FXML
    private VBox pageRoot;

    @FXML
    private ScrollPane wishlistScroll;

    @FXML
    private FlowPane wishlistFlow;

    @FXML
    private VBox emptyBox;

    @FXML
    private Button clearUnpaidButton;

    @FXML
    private Label infoLabel;

    public WishlistController(Navigator navigator, WishlistService wishlistService) {
        this.navigator = Objects.requireNonNull(navigator, "navigator");
        this.wishlistService = Objects.requireNonNull(wishlistService, "wishlistService");
    }

    @FXML
    private void initialize() {
        WishlistUiSupport.configureCardGrid(
                wishlistScroll,
                wishlistFlow,
                state.getItems(),
                this::createWishlistCard,
                ResponsiveLayout.WISH_CARD_HEIGHT);
        WishlistUiSupport.bindStatusLabel(infoLabel, state.statusTextProperty(), state.statusIsErrorProperty());
        if (clearUnpaidButton != null) {
            clearUnpaidButton.disableProperty().bind(state.busyProperty());
        }
        load();
    }

    private void load() {
        runMutation("wishlist-load",
                wishlistService::listMyWishlist,
                items -> "",
                "Could not load your wish list.");
    }

    @FXML
    private void onBrowseCatalogButtonClicked(ActionEvent event) {
        navigator.navigateTo(Screen.CATALOG, null);
    }

    @FXML
    private void onClearUnpaidButtonClicked(ActionEvent event) {
        if (state.busyProperty().get()) {
            return;
        }
        boolean hasOpenItems = state.getItems().stream().anyMatch(item -> "OPEN".equals(item.getStatus()));
        if (!hasOpenItems) {
            state.setSuccess("No unpaid items to clear.");
            return;
        }
        Alert alert = WishlistUiSupport.confirmationDialog(
                pageRoot,
                "Clear Unpaid Items",
                "Remove all unpaid items from your wish list?",
                "Items that already have contributions will stay protected.",
                "Clear Unpaid",
                true);

        Optional<ButtonType> choice = alert.showAndWait();
        if (choice.isEmpty() || choice.get().getButtonData() != ButtonBar.ButtonData.OK_DONE) {
            return;
        }

        state.busyProperty().set(true);
        state.setSuccess("");
        BackgroundTask.run("wishlist-clear",
                () -> new ClearResult(wishlistService.clearWishlist(), wishlistService.listMyWishlist()),
                result -> {
                    state.busyProperty().set(false);
                    state.setItems(result.items());
                    WishlistUiSupport.toggleEmptyState(emptyBox, wishlistScroll, result.items().isEmpty());
                    state.setSuccess(result.removed() > 0
                            ? "Cleared " + result.removed() + " unpaid item(s)."
                            : "No unpaid items to clear.");
                },
                error -> {
                    state.busyProperty().set(false);
                    state.setError(WishlistUiSupport.errorMessage(error, "Could not clear unpaid items."));
                });
    }

    private void editItem(MyWishItem item) {
        if (item == null || state.busyProperty().get()) {
            return;
        }
        Optional<WishlistUiSupport.WishItemFormResult> result = WishlistUiSupport.wishItemDialog(
                pageRoot,
                "Edit Wish Item",
                item.getProductName(),
                item.getPriority(),
                item.getNote(),
                "Save Changes");
        if (result.isEmpty()) {
            return;
        }
        WishlistUiSupport.WishItemFormResult form = result.get();
        runMutation("wishlist-update-item",
                () -> {
                    wishlistService.updateWishItem(item.getWishItemId(), form.priority(), form.note());
                    return wishlistService.listMyWishlist();
                },
                items -> "Updated \"" + item.getProductName() + "\" (Priority " + form.priority() + ").",
                "Could not update wish item.");
    }

    private void removeItem(MyWishItem item) {
        if (item == null || state.busyProperty().get()) {
            return;
        }
        Alert alert = WishlistUiSupport.confirmationDialog(
                pageRoot,
                "Remove Wish Item",
                "Remove \"" + item.getProductName() + "\" from your wish list?",
                "You can add it again later from the Gift Catalog.",
                "Remove",
                true);
        Optional<ButtonType> choice = alert.showAndWait();
        if (choice.isEmpty() || choice.get().getButtonData() != ButtonBar.ButtonData.OK_DONE) {
            return;
        }
        runMutation("wishlist-delete",
                () -> {
                    wishlistService.deleteWishItem(item.getWishItemId());
                    return wishlistService.listMyWishlist();
                },
                items -> "Removed \"" + item.getProductName() + "\".",
                "Could not remove \"" + item.getProductName() + "\".");
    }

    private void watchVideo(MyWishItem item) {
        if (item == null) {
            return;
        }
        navigator.navigateTo(Screen.VIDEO_PLAYER,
                VideoScreenArgs.forWishItem(item.getWishItemId(), item.getProductName()));
    }

    private void runMutation(
            String taskName,
            Callable<List<MyWishItem>> work,
            java.util.function.Function<List<MyWishItem>, String> successMessage,
            String fallbackError) {
        state.busyProperty().set(true);
        state.setSuccess("");
        BackgroundTask.run(taskName, work,
                items -> {
                    state.busyProperty().set(false);
                    state.setItems(items);
                    WishlistUiSupport.toggleEmptyState(emptyBox, wishlistScroll, items.isEmpty());
                    state.setSuccess(successMessage.apply(items));
                },
                error -> {
                    state.busyProperty().set(false);
                    state.setError(WishlistUiSupport.errorMessage(error, fallbackError));
                });
    }

    private record ClearResult(int removed, List<MyWishItem> items) {
    }

    private VBox createWishlistCard(MyWishItem item) {
        Label priorityLabel = new Label("Priority " + item.getPriority());
        priorityLabel.getStyleClass().add("card-chip");

        Label statusLabel = new Label(item.getStatus());
        WishlistUiSupport.applyStatusChipStyle(statusLabel, item.getStatus());

        Label nameLabel = new Label(item.getProductName());
        nameLabel.getStyleClass().add("grid-card-title");
        nameLabel.setWrapText(true);

        Label priceLabel = new Label(WishlistUiSupport.formatPrice(item.getTargetPrice()));
        priceLabel.getStyleClass().add("grid-card-price");

        String note = item.getNote();
        Label noteLabel = new Label(note == null || note.isBlank() ? "No note added." : note);
        noteLabel.getStyleClass().add("grid-card-note");
        noteLabel.setWrapText(true);

        boolean bought = "BOUGHT".equals(item.getStatus());
        boolean open = "OPEN".equals(item.getStatus());

        Button editButton = new Button("Edit");
        editButton.getStyleClass().addAll("secondary-button", "card-action-btn");
        Motion.attachButtonEffects(editButton);
        editButton.setOnAction(event -> editItem(item));
        editButton.disableProperty().bind(Bindings.createBooleanBinding(
                () -> state.busyProperty().get() || !open,
                state.busyProperty()));
        editButton.setVisible(!bought);
        editButton.setManaged(!bought);

        Button removeButton = new Button("Remove");
        removeButton.getStyleClass().addAll("secondary-button", "card-action-btn");
        Motion.attachButtonEffects(removeButton);
        removeButton.setOnAction(event -> removeItem(item));
        removeButton.disableProperty().bind(Bindings.createBooleanBinding(
                () -> state.busyProperty().get() || !open,
                state.busyProperty()));
        removeButton.setVisible(!bought);
        removeButton.setManaged(!bought);

        Button watchVideoButton = new Button("Watch Video");
        watchVideoButton.getStyleClass().addAll("primary-button", "card-action-btn");
        Motion.attachButtonEffects(watchVideoButton);
        watchVideoButton.setOnAction(event -> watchVideo(item));
        watchVideoButton.disableProperty().bind(state.busyProperty());
        watchVideoButton.setVisible(bought);
        watchVideoButton.setManaged(bought);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox top = new HBox(8, priorityLabel, spacer, statusLabel);
        top.setAlignment(Pos.CENTER_LEFT);

        Region vSpacer = new Region();
        VBox.setVgrow(vSpacer, Priority.ALWAYS);

        Region bottomSpacer = new Region();
        HBox.setHgrow(bottomSpacer, Priority.ALWAYS);
        HBox bottom = new HBox(8, priceLabel, bottomSpacer, editButton, removeButton, watchVideoButton);
        bottom.setAlignment(Pos.CENTER_LEFT);

        VBox card = new VBox();
        card.getStyleClass().add("grid-card");
        card.getChildren().addAll(top, nameLabel, noteLabel, vSpacer, bottom);
        return card;
    }
}
