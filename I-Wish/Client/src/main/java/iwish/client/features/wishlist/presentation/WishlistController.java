package iwish.client.features.wishlist.presentation;

import iwish.client.core.navigation.Navigator;
import iwish.client.core.navigation.Screen;
import iwish.client.core.presentation.Motion;
import iwish.client.core.presentation.ResponsiveLayout;
import java.util.Objects;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import org.controlsfx.control.GridCell;
import org.controlsfx.control.GridView;

public final class WishlistController {

    private final Navigator navigator;
    private final ObservableList<WishlistItemCard> items = FXCollections.observableArrayList();

    @FXML
    private VBox pageRoot;

    @FXML
    private GridView<WishlistItemCard> wishlistGridView;

    @FXML
    private Label infoLabel;

    public WishlistController(Navigator navigator) {
        this.navigator = Objects.requireNonNull(navigator, "navigator");
    }

    @FXML
    private void initialize() {
        wishlistGridView.setItems(items);
        wishlistGridView.setHorizontalCellSpacing(ResponsiveLayout.GRID_CELL_SPACING);
        wishlistGridView.setVerticalCellSpacing(ResponsiveLayout.GRID_CELL_SPACING);
        wishlistGridView.setCellHeight(ResponsiveLayout.WISH_CARD_HEIGHT);
        wishlistGridView.setCellFactory(grid -> new WishlistCardCell());
        wishlistGridView.widthProperty().addListener((obs, o, newW) -> updateGridCellWidth(newW.doubleValue()));
        updateGridCellWidth(ResponsiveLayout.WISH_CARD_MIN_WIDTH * 2);

        // TODO(server): load current user's wish list from WishlistService.
        items.setAll(WishlistItemCard.myWishlistSample());
        Motion.enterCard(wishlistGridView);
    }

    private void updateGridCellWidth(double width) {
        if (width <= 0) {
            return;
        }
        wishlistGridView.setCellWidth(ResponsiveLayout.computeGridCellWidth(
                width, ResponsiveLayout.WISH_CARD_MIN_WIDTH, ResponsiveLayout.GRID_CELL_SPACING));
    }

    @FXML
    private void onBrowseCatalogButtonClicked(ActionEvent event) {
        navigator.navigateTo(Screen.CATALOG, null);
    }

    @FXML
    private void onClearUnpaidButtonClicked(ActionEvent event) {
        // TODO(server): call WishlistService.clearUnpaid().
        items.removeIf(item -> "OPEN".equals(item.status()));
        infoLabel.setText("Removed unpaid items from preview list.");
    }

    private final class WishlistCardCell extends GridCell<WishlistItemCard> {
        private final Label categoryLabel = new Label();
        private final Label statusLabel = new Label();
        private final Label nameLabel = new Label();
        private final Label priceLabel = new Label();
        private final Label noteLabel = new Label();
        private final Button removeButton = new Button("Remove");
        private final VBox card = new VBox();

        private WishlistCardCell() {
            categoryLabel.getStyleClass().add("card-chip");
            statusLabel.getStyleClass().add("card-status-chip");
            nameLabel.getStyleClass().add("grid-card-title");
            nameLabel.setWrapText(true);
            priceLabel.getStyleClass().add("grid-card-price");
            noteLabel.getStyleClass().add("grid-card-note");
            noteLabel.setWrapText(true);
            removeButton.getStyleClass().add("secondary-button");
            Motion.attachButtonEffects(removeButton);
            removeButton.setOnAction(event -> {
                WishlistItemCard item = getItem();
                if (item != null) {
                    // TODO(server): call WishlistService.deleteItem(item.id()).
                    items.remove(item);
                }
            });

            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);
            HBox top = new HBox(8, categoryLabel, spacer, statusLabel);
            top.setAlignment(Pos.CENTER_LEFT);

            Region vSpacer = new Region();
            VBox.setVgrow(vSpacer, Priority.ALWAYS);

            HBox bottom = new HBox(8, priceLabel, new Region(), removeButton);
            HBox.setHgrow(bottom.getChildren().get(1), Priority.ALWAYS);
            bottom.setAlignment(Pos.CENTER_LEFT);

            card.getStyleClass().add("grid-card");
            card.getChildren().addAll(top, nameLabel, noteLabel, vSpacer, bottom);
            card.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        }

        @Override
        protected void updateItem(WishlistItemCard item, boolean empty) {
            super.updateItem(item, empty);
            if (empty || item == null) {
                setText(null);
                setGraphic(null);
                return;
            }
            categoryLabel.setText(item.category());
            statusLabel.setText(item.status());
            nameLabel.setText(item.name());
            priceLabel.setText("EGP " + item.price().toPlainString());
            noteLabel.setText(item.note());
            removeButton.setDisable(!"OPEN".equals(item.status()));
            setText(null);
            setGraphic(card);
        }
    }
}
