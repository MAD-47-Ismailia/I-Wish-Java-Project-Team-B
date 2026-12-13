package iwish.client.features.wishlist.presentation;

import iwish.client.core.network.ServiceException;
import iwish.client.core.presentation.Motion;
import iwish.client.core.presentation.ResponsiveLayout;
import java.math.BigDecimal;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.ObservableList;
import javafx.scene.control.Label;
import javafx.util.Callback;
import org.controlsfx.control.GridCell;
import org.controlsfx.control.GridView;

final class WishlistUiSupport {

    private WishlistUiSupport() {
    }

    static <T> void configureGrid(
            GridView<T> grid,
            ObservableList<T> items,
            Callback<GridView<T>, GridCell<T>> cellFactory) {
        grid.setItems(items);
        grid.setHorizontalCellSpacing(ResponsiveLayout.GRID_CELL_SPACING);
        grid.setVerticalCellSpacing(ResponsiveLayout.GRID_CELL_SPACING);
        grid.setCellHeight(ResponsiveLayout.WISH_CARD_HEIGHT);
        grid.setCellFactory(cellFactory);
        grid.widthProperty().addListener((obs, oldW, newW) -> updateCellWidth(grid, newW.doubleValue()));
        updateCellWidth(grid, ResponsiveLayout.WISH_CARD_MIN_WIDTH * 2);
        Motion.enterCard(grid);
    }

    private static <T> void updateCellWidth(GridView<T> grid, double width) {
        if (width <= 0) {
            return;
        }
        grid.setCellWidth(ResponsiveLayout.computeGridCellWidth(
                width, ResponsiveLayout.WISH_CARD_MIN_WIDTH, ResponsiveLayout.GRID_CELL_SPACING));
    }

    static void bindStatusLabel(Label label, StringProperty text, BooleanProperty isError) {
        label.textProperty().bind(text);
        applyStatusStyle(label, isError.get());
        isError.addListener((obs, wasError, nowError) -> applyStatusStyle(label, Boolean.TRUE.equals(nowError)));
    }

    private static void applyStatusStyle(Label label, boolean isError) {
        label.getStyleClass().removeAll("success-text", "error-text");
        label.getStyleClass().add(isError ? "error-text" : "success-text");
    }

    static String formatPrice(BigDecimal price) {
        return price == null ? "EGP 0.00" : "EGP " + price.toPlainString();
    }

    static String errorMessage(Throwable error, String fallback) {
        Throwable current = error;
        while (current != null) {
            if (current instanceof ServiceException serviceEx && serviceEx.getMessage() != null) {
                return serviceEx.getMessage();
            }
            current = current.getCause();
        }
        return fallback;
    }
}
