package iwish.client.features.wishlist.presentation;

import iwish.client.core.navigation.BackgroundTask;
import iwish.client.core.navigation.Navigator;
import iwish.client.core.navigation.Screen;
import iwish.client.core.presentation.Motion;
import iwish.client.features.wishlist.application.WishlistService;
import iwish.common.wishlist.CatalogProduct;
import iwish.common.wishlist.MyWishItem;
import java.util.List;
import java.util.Objects;
import javafx.beans.binding.Bindings;
import javafx.collections.SetChangeListener;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import org.controlsfx.control.GridCell;
import org.controlsfx.control.GridView;

public final class CatalogController {

    private final Navigator navigator;
    private final WishlistService wishlistService;
    private final CatalogState state = new CatalogState();

    @FXML
    private GridView<CatalogProduct> catalogGridView;

    @FXML
    private TextField noteField;

    @FXML
    private Label statusLabel;

    public CatalogController(Navigator navigator, WishlistService wishlistService) {
        this.navigator = Objects.requireNonNull(navigator, "navigator");
        this.wishlistService = Objects.requireNonNull(wishlistService, "wishlistService");
    }

    @FXML
    private void initialize() {
        WishlistUiSupport.configureGrid(catalogGridView, state.getItems(), grid -> new CatalogCardCell());
        WishlistUiSupport.bindStatusLabel(statusLabel, state.statusTextProperty(), state.statusIsErrorProperty());
        if (noteField != null) {
            noteField.disableProperty().bind(state.busyProperty());
        }
        load();
    }

    private void load() {
        state.busyProperty().set(true);
        state.setSuccess("Loading catalog...");
        BackgroundTask.run("catalog-load",
                () -> new CatalogLoadData(wishlistService.listCatalog(), wishlistService.listMyWishlist()),
                data -> {
                    state.busyProperty().set(false);
                    state.setCatalog(data.catalog(), data.mine());
                    if (data.catalog().isEmpty()) {
                        state.setSuccess("No active catalog items available right now.");
                    } else {
                        state.setSuccess("");
                    }
                },
                error -> {
                    state.busyProperty().set(false);
                    state.setError(WishlistUiSupport.errorMessage(error, "Could not load the catalog."));
                });
    }

    private void addItem(CatalogProduct product) {
        if (product == null || state.busyProperty().get() || state.isInWishlist(product.getProductId())) {
            return;
        }
        String note = noteField == null ? null : noteField.getText();
        state.busyProperty().set(true);
        state.setSuccess("");
        BackgroundTask.run("wishlist-add",
                () -> wishlistService.addToWishlist(product.getProductId(), note),
                wishItemId -> {
                    state.busyProperty().set(false);
                    state.markAdded(product.getProductId());
                    if (noteField != null) {
                        noteField.clear();
                    }
                    state.setSuccess("Added \"" + product.getName() + "\" to your wish list.");
                },
                error -> {
                    state.busyProperty().set(false);
                    state.setError(WishlistUiSupport.errorMessage(error,
                            "Could not add \"" + product.getName() + "\" to your wish list."));
                });
    }

    @FXML
    private void onBackButtonClicked(ActionEvent event) {
        if (!navigator.back()) {
            navigator.show(Screen.WISHLIST);
        }
    }

    private record CatalogLoadData(List<CatalogProduct> catalog, List<MyWishItem> mine) {
    }

    private final class CatalogCardCell extends GridCell<CatalogProduct> {
        private final Label categoryLabel = new Label();
        private final Label nameLabel = new Label();
        private final Label priceLabel = new Label();
        private final Label descriptionLabel = new Label();
        private final Button addButton = new Button("Add to Wish List");
        private final VBox card = new VBox();

        private CatalogCardCell() {
            categoryLabel.getStyleClass().add("card-chip");
            nameLabel.getStyleClass().add("grid-card-title");
            nameLabel.setWrapText(true);
            priceLabel.getStyleClass().add("grid-card-price");
            descriptionLabel.getStyleClass().add("grid-card-note");
            descriptionLabel.setWrapText(true);
            addButton.getStyleClass().add("primary-button");
            Motion.attachButtonEffects(addButton);
            addButton.setOnAction(event -> addItem(getItem()));

            state.getWishlistProductIds().addListener((SetChangeListener<Integer>) change -> updateButtonState(getItem()));
            addButton.disableProperty().bind(Bindings.createBooleanBinding(
                    () -> {
                        CatalogProduct current = getItem();
                        return state.busyProperty().get()
                                || current == null
                                || state.isInWishlist(current.getProductId());
                    },
                    state.busyProperty(),
                    itemProperty(),
                    state.getWishlistProductIds()));

            Region vSpacer = new Region();
            VBox.setVgrow(vSpacer, Priority.ALWAYS);

            HBox bottom = new HBox(8, priceLabel, new Region(), addButton);
            HBox.setHgrow(bottom.getChildren().get(1), Priority.ALWAYS);
            bottom.setAlignment(Pos.CENTER_LEFT);

            card.getStyleClass().add("grid-card");
            card.getChildren().addAll(categoryLabel, nameLabel, descriptionLabel, vSpacer, bottom);
            card.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        }

        private void updateButtonState(CatalogProduct product) {
            boolean inWishlist = product != null && state.isInWishlist(product.getProductId());
            addButton.setText(inWishlist ? "In Wish List" : "Add to Wish List");
        }

        @Override
        protected void updateItem(CatalogProduct item, boolean empty) {
            super.updateItem(item, empty);
            if (empty || item == null) {
                setText(null);
                setGraphic(null);
                return;
            }
            categoryLabel.setText(item.getCategoryName());
            nameLabel.setText(item.getName());
            priceLabel.setText(WishlistUiSupport.formatPrice(item.getPrice()));
            String description = item.getDescription();
            descriptionLabel.setText(description == null || description.isBlank() ? "No description." : description);
            updateButtonState(item);
            setText(null);
            setGraphic(card);
        }
    }
}
