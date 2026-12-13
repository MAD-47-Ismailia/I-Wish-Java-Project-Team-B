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
import javafx.collections.ListChangeListener;
import javafx.collections.SetChangeListener;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.Toggle;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.FlowPane;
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
    private final ToggleGroup categoryGroup = new ToggleGroup();

    @FXML
    private TextField searchField;

    @FXML
    private Button clearFiltersButton;

    @FXML
    private FlowPane categoryFilterPane;

    @FXML
    private Label countLabel;

    @FXML
    private GridView<CatalogProduct> catalogGridView;

    @FXML
    private VBox emptyBox;

    @FXML
    private Label emptyTitleLabel;

    @FXML
    private Label emptySubtitleLabel;

    @FXML
    private Button emptyResetButton;

    @FXML
    private Label statusLabel;

    public CatalogController(Navigator navigator, WishlistService wishlistService) {
        this.navigator = Objects.requireNonNull(navigator, "navigator");
        this.wishlistService = Objects.requireNonNull(wishlistService, "wishlistService");
    }

    @FXML
    private void initialize() {
        WishlistUiSupport.configureGrid(catalogGridView, state.getVisibleItems(), grid -> new CatalogCardCell());
        WishlistUiSupport.bindStatusLabel(statusLabel, state.statusTextProperty(), state.statusIsErrorProperty());
        if (searchField != null) {
            searchField.textProperty().bindBidirectional(state.searchQueryProperty());
        }
        categoryGroup.selectedToggleProperty().addListener((obs, oldToggle, newToggle) -> {
            if (newToggle == null) {
                if (oldToggle != null) {
                    oldToggle.setSelected(true);
                } else {
                    state.setSelectedCategory(CatalogState.ALL_CATEGORIES);
                }
                return;
            }
            Object data = newToggle.getUserData();
            if (data instanceof String category) {
                state.setSelectedCategory(category);
            }
        });
        state.selectedCategoryProperty().addListener((obs, oldCat, newCat) -> syncCategorySelection(newCat));
        state.getCategories().addListener((ListChangeListener<String>) change -> rebuildCategoryChips());
        state.getVisibleItems().addListener((ListChangeListener<CatalogProduct>) change -> refreshFilterUi());
        rebuildCategoryChips();
        refreshFilterUi();
        load();
    }

    private void rebuildCategoryChips() {
        if (categoryFilterPane == null) {
            return;
        }
        categoryFilterPane.getChildren().clear();
        categoryGroup.getToggles().clear();
        String activeCategory = state.selectedCategoryProperty().get();
        for (String category : state.getCategories()) {
            ToggleButton chip = new ToggleButton(category);
            chip.getStyleClass().add("filter-chip-btn");
            chip.setUserData(category);
            chip.setToggleGroup(categoryGroup);
            if (category.equalsIgnoreCase(activeCategory)) {
                chip.setSelected(true);
            }
            categoryFilterPane.getChildren().add(chip);
        }
    }

    private void syncCategorySelection(String activeCategory) {
        for (Toggle toggle : categoryGroup.getToggles()) {
            if (toggle.getUserData() instanceof String category && category.equalsIgnoreCase(activeCategory)) {
                if (!toggle.isSelected()) {
                    toggle.setSelected(true);
                }
                return;
            }
        }
    }

    private void refreshFilterUi() {
        int total = state.getItems().size();
        int visible = state.getVisibleItems().size();
        boolean filtering = state.hasActiveFilter();
        if (countLabel != null) {
            if (total == 0) {
                countLabel.setText("");
            } else if (filtering) {
                countLabel.setText(visible + " of " + total + " gifts");
            } else {
                countLabel.setText(total + (total == 1 ? " gift" : " gifts"));
            }
        }
        if (clearFiltersButton != null) {
            clearFiltersButton.setVisible(filtering);
            clearFiltersButton.setManaged(filtering);
        }
        boolean empty = visible == 0 && !state.busyProperty().get();
        WishlistUiSupport.toggleEmptyState(emptyBox, catalogGridView, empty);
        if (emptyTitleLabel != null && emptySubtitleLabel != null) {
            boolean filteredOut = empty && total > 0 && filtering;
            emptyTitleLabel.setText(filteredOut ? "No matching gifts" : "No catalog items available");
            emptySubtitleLabel.setText(filteredOut
                    ? "Try a different search keyword or select All categories."
                    : "Ask the server admin to add or activate catalog items.");
            if (emptyResetButton != null) {
                emptyResetButton.setVisible(filteredOut);
                emptyResetButton.setManaged(filteredOut);
            }
        }
    }

    @FXML
    private void onClearFiltersClicked(ActionEvent event) {
        state.clearFilters();
    }

    private void load() {
        state.busyProperty().set(true);
        state.setSuccess("Loading catalog...");
        refreshFilterUi();
        BackgroundTask.run("catalog-load",
                () -> new CatalogLoadData(wishlistService.listCatalog(), wishlistService.listMyWishlist()),
                data -> {
                    state.busyProperty().set(false);
                    state.setCatalog(data.catalog(), data.mine());
                    refreshFilterUi();
                    state.setSuccess("");
                },
                error -> {
                    state.busyProperty().set(false);
                    refreshFilterUi();
                    state.setError(WishlistUiSupport.errorMessage(error, "Could not load the catalog."));
                });
    }

    private void addItem(CatalogProduct product) {
        if (product == null || state.busyProperty().get() || state.isInWishlist(product.getProductId())) {
            return;
        }
        state.busyProperty().set(true);
        state.setSuccess("");
        BackgroundTask.run("wishlist-add",
                () -> wishlistService.addToWishlist(product.getProductId(), null),
                wishItemId -> {
                    state.busyProperty().set(false);
                    state.markAdded(product.getProductId());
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
            addButton.getStyleClass().addAll("primary-button", "card-action-btn");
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
