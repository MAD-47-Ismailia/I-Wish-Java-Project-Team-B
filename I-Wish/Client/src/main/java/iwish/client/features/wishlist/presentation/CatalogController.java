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

public final class CatalogController {

    private final Navigator navigator;
    private final ObservableList<WishlistItemCard> catalogItems = FXCollections.observableArrayList();

    @FXML
    private GridView<WishlistItemCard> catalogGridView;

    @FXML
    private Label statusLabel;

    public CatalogController(Navigator navigator) {
        this.navigator = Objects.requireNonNull(navigator, "navigator");
    }

    @FXML
    private void initialize() {
        catalogGridView.setItems(catalogItems);
        catalogGridView.setHorizontalCellSpacing(ResponsiveLayout.GRID_CELL_SPACING);
        catalogGridView.setVerticalCellSpacing(ResponsiveLayout.GRID_CELL_SPACING);
        catalogGridView.setCellHeight(ResponsiveLayout.WISH_CARD_HEIGHT);
        catalogGridView.setCellFactory(grid -> new CatalogCardCell());
        catalogGridView.widthProperty().addListener((obs, o, newW) -> updateGridCellWidth(newW.doubleValue()));
        updateGridCellWidth(ResponsiveLayout.WISH_CARD_MIN_WIDTH * 2);

        // TODO(server): load active items from WishlistService.listCatalog().
        catalogItems.setAll(WishlistItemCard.catalogSample());
        Motion.enterCard(catalogGridView);
    }

    private void updateGridCellWidth(double width) {
        if (width <= 0) {
            return;
        }
        catalogGridView.setCellWidth(ResponsiveLayout.computeGridCellWidth(
                width, ResponsiveLayout.WISH_CARD_MIN_WIDTH, ResponsiveLayout.GRID_CELL_SPACING));
    }

    @FXML
    private void onBackButtonClicked(ActionEvent event) {
        if (!navigator.back()) {
            navigator.show(Screen.WISHLIST);
        }
    }

    private final class CatalogCardCell extends GridCell<WishlistItemCard> {
        private final Label categoryLabel = new Label();
        private final Label nameLabel = new Label();
        private final Label priceLabel = new Label();
        private final Label noteLabel = new Label();
        private final Button addButton = new Button("Add to Wish List");
        private final VBox card = new VBox();

        private CatalogCardCell() {
            categoryLabel.getStyleClass().add("card-chip");
            nameLabel.getStyleClass().add("grid-card-title");
            nameLabel.setWrapText(true);
            priceLabel.getStyleClass().add("grid-card-price");
            noteLabel.getStyleClass().add("grid-card-note");
            noteLabel.setWrapText(true);
            addButton.getStyleClass().add("primary-button");
            Motion.attachButtonEffects(addButton);
            addButton.setOnAction(event -> {
                WishlistItemCard item = getItem();
                if (item != null) {
                    // TODO(server): call WishlistService.addItem(item.id(), "").
                    statusLabel.setText("Added \"" + item.name() + "\" to preview wish list.");
                }
            });

            Region vSpacer = new Region();
            VBox.setVgrow(vSpacer, Priority.ALWAYS);

            HBox bottom = new HBox(8, priceLabel, new Region(), addButton);
            HBox.setHgrow(bottom.getChildren().get(1), Priority.ALWAYS);
            bottom.setAlignment(Pos.CENTER_LEFT);

            card.getStyleClass().add("grid-card");
            card.getChildren().addAll(categoryLabel, nameLabel, noteLabel, vSpacer, bottom);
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
            nameLabel.setText(item.name());
            priceLabel.setText("EGP " + item.price().toPlainString());
            noteLabel.setText(item.note());
            setText(null);
            setGraphic(card);
        }
    }
}
