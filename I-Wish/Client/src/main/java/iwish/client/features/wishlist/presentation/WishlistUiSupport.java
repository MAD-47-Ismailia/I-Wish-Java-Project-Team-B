package iwish.client.features.wishlist.presentation;

import iwish.client.core.network.ServiceException;
import iwish.client.core.presentation.Motion;
import iwish.client.core.presentation.ResponsiveLayout;
import java.math.BigDecimal;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.ObservableList;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.control.TextInputDialog;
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

    static void applyStatusChipStyle(Label chip, String status) {
        chip.getStyleClass().removeAll("card-status-chip", "status-chip-open", "status-chip-success");
        boolean success = "FUNDED".equals(status) || "BOUGHT".equals(status);
        chip.getStyleClass().add(success ? "status-chip-success" : "status-chip-open");
    }

    static void toggleEmptyState(Node emptyBox, Node contentNode, boolean empty) {
        if (emptyBox != null) {
            emptyBox.setVisible(empty);
            emptyBox.setManaged(empty);
        }
        if (contentNode != null) {
            contentNode.setVisible(!empty);
            contentNode.setManaged(!empty);
        }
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

    static Alert confirmationDialog(
            Parent ownerRoot,
            String title,
            String header,
            String content,
            String confirmLabel,
            boolean destructive) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle(title);
        alert.setHeaderText(header);
        alert.setContentText(content);
        alert.setGraphic(null);
        ButtonType confirmType = new ButtonType(confirmLabel, ButtonBar.ButtonData.OK_DONE);
        alert.getButtonTypes().setAll(confirmType, ButtonType.CANCEL);
        styleDialog(alert, ownerRoot, confirmType, destructive);
        return alert;
    }

    static TextInputDialog textInputDialog(
            Parent ownerRoot,
            String title,
            String header,
            String content,
            String initialValue,
            String confirmLabel) {
        TextInputDialog dialog = new TextInputDialog(initialValue);
        dialog.setTitle(title);
        dialog.setHeaderText(header);
        dialog.setContentText(content);
        dialog.setGraphic(null);
        ButtonType saveType = new ButtonType(confirmLabel, ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().setAll(saveType, ButtonType.CANCEL);
        dialog.getEditor().getStyleClass().add("field-input");
        styleDialog(dialog, ownerRoot, saveType, false);
        return dialog;
    }

    private static void styleDialog(
            Dialog<?> dialog,
            Parent ownerRoot,
            ButtonType confirmType,
            boolean destructive) {
        dialog.setResizable(false);
        DialogPane pane = dialog.getDialogPane();
        pane.getStyleClass().add("wishlist-dialog");
        if (ownerRoot != null && ownerRoot.getScene() != null) {
            dialog.initOwner(ownerRoot.getScene().getWindow());
            for (String sheet : ownerRoot.getScene().getStylesheets()) {
                if (!pane.getStylesheets().contains(sheet)) {
                    pane.getStylesheets().add(sheet);
                }
            }
            for (String sheet : ownerRoot.getStylesheets()) {
                if (!pane.getStylesheets().contains(sheet)) {
                    pane.getStylesheets().add(sheet);
                }
            }
            if (ownerRoot.getScene().getRoot().getStyleClass().contains("theme-dark")) {
                pane.getStyleClass().add("theme-dark");
            }
        }
        styleDialogButton(pane.lookupButton(confirmType), destructive ? "danger-button" : "primary-button");
        styleDialogButton(pane.lookupButton(ButtonType.CANCEL), "secondary-button");
    }

    private static void styleDialogButton(Node node, String styleClass) {
        if (node instanceof Button button) {
            button.getStyleClass().add(styleClass);
            Motion.attachButtonEffects(button);
        }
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
