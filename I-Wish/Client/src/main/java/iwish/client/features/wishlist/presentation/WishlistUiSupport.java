package iwish.client.features.wishlist.presentation;

import iwish.client.core.network.ServiceException;
import iwish.client.core.presentation.Motion;
import iwish.client.core.presentation.ResponsiveLayout;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import javafx.beans.binding.Bindings;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

final class WishlistUiSupport {

    private WishlistUiSupport() {
    }

    static <T> void configureCardGrid(
            ScrollPane scrollPane,
            FlowPane flowPane,
            ObservableList<T> items,
            Function<T, Region> cardFactory,
            double cardHeight) {
        flowPane.setHgap(ResponsiveLayout.GRID_CELL_SPACING);
        flowPane.setVgap(ResponsiveLayout.GRID_CELL_SPACING);
        flowPane.setPadding(new Insets(4));
        Runnable renderCards = () -> {
            List<Region> cards = new ArrayList<>(items.size());
            for (T item : items) {
                if (item != null) {
                    Region card = cardFactory.apply(item);
                    card.setMinHeight(cardHeight);
                    card.setPrefHeight(cardHeight);
                    cards.add(card);
                }
            }
            flowPane.getChildren().setAll(cards);
            updateFlowCardWidths(scrollPane, flowPane);
        };
        items.addListener((ListChangeListener<T>) change -> renderCards.run());
        scrollPane.viewportBoundsProperty().addListener((obs, oldB, newB) -> updateFlowCardWidths(scrollPane, flowPane));
        flowPane.widthProperty().addListener((obs, oldW, newW) -> updateFlowCardWidths(scrollPane, flowPane));
        renderCards.run();
        Motion.enterCard(scrollPane);
    }

    private static void updateFlowCardWidths(ScrollPane scrollPane, FlowPane flowPane) {
        double viewportWidth = scrollPane.getViewportBounds() != null
                ? scrollPane.getViewportBounds().getWidth()
                : flowPane.getWidth();
        double available = viewportWidth - flowPane.getPadding().getLeft() - flowPane.getPadding().getRight();
        if (available <= 0) {
            return;
        }
        double cardWidth = ResponsiveLayout.computeGridCellWidth(
                available, ResponsiveLayout.WISH_CARD_MIN_WIDTH, ResponsiveLayout.GRID_CELL_SPACING);
        for (Node child : flowPane.getChildren()) {
            if (child instanceof Region region) {
                region.setMinWidth(cardWidth);
                region.setPrefWidth(cardWidth);
                region.setMaxWidth(cardWidth);
            }
        }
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

    static String clearedMessage(int removed, int remaining) {
        if (removed <= 0) {
            return "No unbought items to clear.";
        }
        return "Cleared " + removed + " item(s). " + remaining + " item(s) remain.";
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

    static final int MAX_NOTE_LENGTH = 255;

    record WishItemFormResult(int priority, String note) {
    }

    static Optional<WishItemFormResult> wishItemDialog(
            Parent ownerRoot,
            String title,
            String header,
            int initialPriority,
            String initialNote,
            String confirmLabel) {
        Dialog<WishItemFormResult> dialog = new Dialog<>();
        dialog.setTitle(title);
        dialog.setHeaderText(header);
        dialog.setGraphic(null);

        ButtonType saveType = new ButtonType(confirmLabel, ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().setAll(saveType, ButtonType.CANCEL);

        int defaultPriority = initialPriority >= 1 && initialPriority <= 5 ? initialPriority : 1;
        ToggleGroup priorityGroup = new ToggleGroup();
        HBox priorityRow = new HBox(8);
        priorityRow.setAlignment(Pos.CENTER_LEFT);
        for (int p = 1; p <= 5; p++) {
            ToggleButton chip = new ToggleButton(String.valueOf(p));
            chip.getStyleClass().add("filter-chip-btn");
            chip.setUserData(p);
            chip.setToggleGroup(priorityGroup);
            if (p == defaultPriority) {
                chip.setSelected(true);
            }
            priorityRow.getChildren().add(chip);
        }
        priorityGroup.selectedToggleProperty().addListener((obs, oldToggle, newToggle) -> {
            if (newToggle == null && oldToggle != null) {
                oldToggle.setSelected(true);
            }
        });

        Label priorityLabel = new Label("Priority");
        priorityLabel.getStyleClass().add("field-label");
        Label priorityHint = new Label("1 = Highest priority  ·  5 = Lowest priority");
        priorityHint.getStyleClass().add("help-text");

        Label noteLabel = new Label("Note (optional)");
        noteLabel.getStyleClass().add("field-label");
        TextField noteField = new TextField(initialNote == null ? "" : initialNote);
        noteField.getStyleClass().add("field-input");
        noteField.setPromptText("Color, size, edition, or gift hint (max 255 chars)");

        Label validationLabel = new Label("Note cannot exceed " + MAX_NOTE_LENGTH + " characters.");
        validationLabel.getStyleClass().add("error-text");
        var tooLong = Bindings.createBooleanBinding(
                () -> noteField.getText() != null && noteField.getText().trim().length() > MAX_NOTE_LENGTH,
                noteField.textProperty());
        validationLabel.visibleProperty().bind(tooLong);
        validationLabel.managedProperty().bind(tooLong);

        VBox content = new VBox(8, priorityLabel, priorityRow, priorityHint, noteLabel, noteField, validationLabel);
        dialog.getDialogPane().setContent(content);
        styleDialog(dialog, ownerRoot, saveType, false);

        Node saveNode = dialog.getDialogPane().lookupButton(saveType);
        if (saveNode != null) {
            saveNode.disableProperty().bind(tooLong);
        }

        dialog.setResultConverter(buttonType -> {
            if (buttonType != saveType) {
                return null;
            }
            int chosenPriority = defaultPriority;
            if (priorityGroup.getSelectedToggle() != null
                    && priorityGroup.getSelectedToggle().getUserData() instanceof Integer value) {
                chosenPriority = value;
            }
            return new WishItemFormResult(chosenPriority, noteField.getText());
        });
        return dialog.showAndWait();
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
