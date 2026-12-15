package iwish.client.core.presentation;

import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.DialogPane;

public final class DialogStyle {

    private DialogStyle() {
    }

    public static Alert confirmation(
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
        apply(alert, ownerRoot, destructive, confirmType);
        return alert;
    }

    public static void apply(
            Dialog<?> dialog,
            Parent ownerRoot,
            boolean destructive,
            ButtonType... confirmTypes) {
        dialog.setResizable(false);
        DialogPane pane = dialog.getDialogPane();
        pane.getStyleClass().add("wishlist-dialog");
        String wishlistSheet = DialogStyle.class.getResource("/iwish/client/styles/wishlist.css").toExternalForm();
        if (!pane.getStylesheets().contains(wishlistSheet)) {
            pane.getStylesheets().add(wishlistSheet);
        }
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
        for (ButtonType type : confirmTypes) {
            styleButton(pane.lookupButton(type), destructive ? "danger-button" : "primary-button");
        }
        styleButton(pane.lookupButton(ButtonType.CANCEL), "secondary-button");
    }

    private static void styleButton(Node node, String styleClass) {
        if (node instanceof Button button) {
            button.getStyleClass().add(styleClass);
            ButtonBar.setButtonUniformSize(button, false);
            Motion.attachButtonEffects(button);
        }
    }
}
