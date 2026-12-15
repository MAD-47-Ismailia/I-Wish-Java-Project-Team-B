package iwish.client.features.notification.presentation;

import iwish.common.notification.Notification;
import java.util.function.Consumer;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

public final class NotificationCell extends ListCell<Notification> {
    private static final double ACTIONS_WIDTH = 170;

    private final Label typeLabel = new Label();
    private final Label messageLabel = new Label();
    private final Label metaLabel = new Label();
    private final Button actionButton = new Button();
    private final Button markReadButton = new Button();
    private final HBox card;

    public NotificationCell(Consumer<Notification> onMarkRead, Consumer<Notification> onAction) {
        messageLabel.setWrapText(true);
        messageLabel.getStyleClass().add("notification-message");
        metaLabel.getStyleClass().add("notification-meta");

        actionButton.getStyleClass().add("action-secondary");
        markReadButton.getStyleClass().add("action-secondary");
        actionButton.setMaxWidth(Double.MAX_VALUE);
        markReadButton.setMaxWidth(Double.MAX_VALUE);
        actionButton.setOnAction(event -> {
            if (getItem() != null) {
                onAction.accept(getItem());
            }
        });
        markReadButton.setOnAction(event -> {
            if (getItem() != null) {
                onMarkRead.accept(getItem());
            }
        });

        VBox text = new VBox(4, typeLabel, messageLabel, metaLabel);
        text.setMinWidth(0);
        HBox.setHgrow(text, Priority.ALWAYS);
        VBox actions = new VBox(12, actionButton, markReadButton);
        actions.setMinWidth(ACTIONS_WIDTH);
        actions.setPrefWidth(ACTIONS_WIDTH);
        actions.setMaxWidth(ACTIONS_WIDTH);

        card = new HBox(text, actions);
        card.setAlignment(Pos.CENTER_LEFT);
        card.setMinWidth(0);
        card.prefWidthProperty().bind(widthProperty().subtract(4));
        getStyleClass().add("notification-cell");
    }

    @Override
    protected void updateItem(Notification item, boolean empty) {
        super.updateItem(item, empty);
        if (empty || item == null) {
            setText(null);
            setGraphic(null);
            return;
        }
        boolean read = item.isRead();
        typeLabel.setText(typeText(item.getType()));
        typeLabel.getStyleClass().setAll("notification-type");
        if ("CONTRIBUTION_REFUNDED".equals(item.getType())) {
            typeLabel.getStyleClass().add("notification-type-warning");
        }
        messageLabel.setText(item.getMessage());
        String ago = NotificationActions.timeAgo(item.getCreatedAtMillis(), System.currentTimeMillis());
        metaLabel.setText((read ? "Read" : "Unread") + (ago.isEmpty() ? "" : "  ·  " + ago));
        actionButton.setText(actionFor(item.getType()));
        boolean actionable = NotificationActions.hasAction(item.getType());
        actionButton.setVisible(actionable);
        actionButton.setManaged(actionable);
        markReadButton.setText(read ? "Read" : "Mark as Read");
        markReadButton.setDisable(read);
        card.getStyleClass().setAll("notification-card");
        if (read) {
            card.getStyleClass().add("notification-card-read");
        }
        setText(null);
        setGraphic(card);
    }

    static String typeText(String type) {
        if ("CONTRIBUTION_ADDED".equals(type)) {
            return "NEW CONTRIBUTION";
        }
        return type == null ? "NOTIFICATION" : type.replace('_', ' ');
    }

    static String actionFor(String type) {
        if (type == null) {
            return "Open";
        }
        return switch (type) {
            case "FRIEND_REQUEST" -> "Review Request";
            case "FRIEND_ACCEPTED" -> "View Friends";
            case "GIFT_COMPLETED" -> "Upload Video";
            case "GIFT_RECEIVED" -> "View Gift";
            case "CONTRIBUTION_ADDED" -> "See Progress";
            case "CHAT_MESSAGE" -> "Open Chat";
            default -> "Open";
        };
    }
}
