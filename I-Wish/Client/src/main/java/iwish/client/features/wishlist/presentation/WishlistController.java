package iwish.client.features.wishlist.presentation;

import iwish.client.core.navigation.BackgroundTask;
import iwish.client.core.navigation.Navigator;
import iwish.client.core.navigation.Screen;
import iwish.client.core.navigation.VideoScreenArgs;
import iwish.client.core.presentation.Motion;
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
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextInputDialog;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import org.controlsfx.control.GridCell;
import org.controlsfx.control.GridView;

public final class WishlistController {

    private final Navigator navigator;
    private final WishlistService wishlistService;
    private final MyWishlistState state = new MyWishlistState();

    @FXML
    private VBox pageRoot;

    @FXML
    private GridView<MyWishItem> wishlistGridView;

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
        WishlistUiSupport.configureGrid(wishlistGridView, state.getItems(), grid -> new WishlistCardCell());
        WishlistUiSupport.bindStatusLabel(infoLabel, state.statusTextProperty(), state.statusIsErrorProperty());
        if (clearUnpaidButton != null) {
            clearUnpaidButton.disableProperty().bind(state.busyProperty());
        }
        load();
    }

    private void load() {
        runMutation("wishlist-load",
                wishlistService::listMyWishlist,
                items -> items.isEmpty() ? "Your wish list is empty. Browse the catalog to add items." : "",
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
        state.busyProperty().set(true);
        state.setSuccess("");
        BackgroundTask.run("wishlist-clear",
                () -> new ClearResult(wishlistService.clearWishlist(), wishlistService.listMyWishlist()),
                result -> {
                    state.busyProperty().set(false);
                    state.setItems(result.items());
                    state.setSuccess(result.removed() > 0
                            ? "Cleared " + result.removed() + " unpaid item(s)."
                            : "No unpaid items to clear.");
                },
                error -> {
                    state.busyProperty().set(false);
                    state.setError(WishlistUiSupport.errorMessage(error, "Could not clear unpaid items."));
                });
    }

    private void editNote(MyWishItem item) {
        if (item == null || state.busyProperty().get()) {
            return;
        }
        TextInputDialog dialog = new TextInputDialog(item.getNote() == null ? "" : item.getNote());
        dialog.setTitle("Edit Note");
        dialog.setHeaderText(item.getProductName());
        dialog.setContentText("Note:");
        if (pageRoot != null && pageRoot.getScene() != null) {
            dialog.initOwner(pageRoot.getScene().getWindow());
        }
        Optional<String> result = dialog.showAndWait();
        if (result.isEmpty()) {
            return;
        }
        String newNote = result.get();
        runMutation("wishlist-update-note",
                () -> {
                    wishlistService.updateNote(item.getWishItemId(), newNote);
                    return wishlistService.listMyWishlist();
                },
                items -> "Updated note for \"" + item.getProductName() + "\".",
                "Could not update note.");
    }

    private void removeItem(MyWishItem item) {
        if (item == null || state.busyProperty().get()) {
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
                    state.setSuccess(successMessage.apply(items));
                },
                error -> {
                    state.busyProperty().set(false);
                    state.setError(WishlistUiSupport.errorMessage(error, fallbackError));
                });
    }

    private record ClearResult(int removed, List<MyWishItem> items) {
    }

    private final class WishlistCardCell extends GridCell<MyWishItem> {
        private final Label priorityLabel = new Label();
        private final Label statusLabel = new Label();
        private final Label nameLabel = new Label();
        private final Label priceLabel = new Label();
        private final Label noteLabel = new Label();
        private final Button editNoteButton = new Button("Edit Note");
        private final Button removeButton = new Button("Remove");
        private final Button watchVideoButton = new Button("Watch Video");
        private final VBox card = new VBox();

        private WishlistCardCell() {
            priorityLabel.getStyleClass().add("card-chip");
            statusLabel.getStyleClass().add("card-status-chip");
            nameLabel.getStyleClass().add("grid-card-title");
            nameLabel.setWrapText(true);
            priceLabel.getStyleClass().add("grid-card-price");
            noteLabel.getStyleClass().add("grid-card-note");
            noteLabel.setWrapText(true);
            editNoteButton.getStyleClass().add("secondary-button");
            removeButton.getStyleClass().add("secondary-button");
            watchVideoButton.getStyleClass().add("primary-button");
            Motion.attachButtonEffects(editNoteButton);
            Motion.attachButtonEffects(removeButton);
            Motion.attachButtonEffects(watchVideoButton);
            editNoteButton.setOnAction(event -> editNote(getItem()));
            removeButton.setOnAction(event -> removeItem(getItem()));
            watchVideoButton.setOnAction(event -> watchVideo(getItem()));
            watchVideoButton.disableProperty().bind(state.busyProperty());

            bindOpenActionDisable(editNoteButton);
            bindOpenActionDisable(removeButton);

            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);
            HBox top = new HBox(8, priorityLabel, spacer, statusLabel);
            top.setAlignment(Pos.CENTER_LEFT);

            Region vSpacer = new Region();
            VBox.setVgrow(vSpacer, Priority.ALWAYS);

            Region bottomSpacer = new Region();
            HBox.setHgrow(bottomSpacer, Priority.ALWAYS);
            HBox bottom = new HBox(8, priceLabel, bottomSpacer, editNoteButton, removeButton, watchVideoButton);
            bottom.setAlignment(Pos.CENTER_LEFT);

            card.getStyleClass().add("grid-card");
            card.getChildren().addAll(top, nameLabel, noteLabel, vSpacer, bottom);
            card.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        }

        private void bindOpenActionDisable(Button button) {
            button.disableProperty().bind(Bindings.createBooleanBinding(
                    () -> {
                        MyWishItem current = getItem();
                        return state.busyProperty().get()
                                || current == null
                                || !"OPEN".equals(current.getStatus());
                    },
                    state.busyProperty(),
                    itemProperty()));
        }

        @Override
        protected void updateItem(MyWishItem item, boolean empty) {
            super.updateItem(item, empty);
            if (empty || item == null) {
                setText(null);
                setGraphic(null);
                return;
            }
            priorityLabel.setText("Priority " + item.getPriority());
            statusLabel.setText(item.getStatus());
            nameLabel.setText(item.getProductName());
            priceLabel.setText(WishlistUiSupport.formatPrice(item.getTargetPrice()));
            String note = item.getNote();
            noteLabel.setText(note == null || note.isBlank() ? "No note added." : note);
            boolean bought = "BOUGHT".equals(item.getStatus());
            editNoteButton.setVisible(!bought);
            editNoteButton.setManaged(!bought);
            removeButton.setVisible(!bought);
            removeButton.setManaged(!bought);
            watchVideoButton.setVisible(bought);
            watchVideoButton.setManaged(bought);
            setText(null);
            setGraphic(card);
        }
    }
}
