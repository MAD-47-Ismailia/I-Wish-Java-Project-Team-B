package iwish.client.features.chat.presentation;

import iwish.common.chat.ChatMessage;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.function.IntFunction;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.layout.VBox;

public final class MessageCell extends ListCell<ChatMessage> {

    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.systemDefault());

    private final int currentUserId;
    private final IntFunction<String> senderName;
    private final Label metaLabel = new Label();
    private final Label bodyLabel = new Label();
    private final Label statusLabel = new Label("Delivered");
    private final VBox card = new VBox(metaLabel, bodyLabel, statusLabel);

    public MessageCell(int currentUserId, IntFunction<String> senderName) {
        this.currentUserId = currentUserId;
        this.senderName = senderName;
        metaLabel.getStyleClass().add("message-meta");
        statusLabel.getStyleClass().add("message-meta");
        bodyLabel.setWrapText(true);
        card.setMinWidth(0);
        card.prefWidthProperty().bind(widthProperty().subtract(4));
        getStyleClass().add("message-cell");
    }

    @Override
    protected void updateItem(ChatMessage message, boolean empty) {
        super.updateItem(message, empty);
        if (empty || message == null) {
            setText(null);
            setGraphic(null);
            return;
        }
        boolean mine = message.getSenderId() == currentUserId;
        String who = mine ? "You" : senderName.apply(message.getSenderId());
        String time = message.getSentAt() == null ? "" : " • " + TIME_FORMAT.format(message.getSentAt());

        card.getStyleClass().setAll("message-card", mine ? "message-card-mine" : "message-card-theirs");
        metaLabel.setText(who + time);
        if (message.isDeleted()) {
            bodyLabel.setText("This message was deleted.");
            bodyLabel.getStyleClass().setAll("message-body", "message-body-deleted");
        } else {
            bodyLabel.setText(message.getBody());
            bodyLabel.getStyleClass().setAll("message-body");
        }
        statusLabel.setVisible(mine);
        statusLabel.setManaged(mine);

        setText(null);
        setGraphic(card);
    }
}
