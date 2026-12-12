package iwish.client.features.chat.presentation;

import iwish.client.core.navigation.ChatRoomArgs;
import iwish.client.core.navigation.NavigationAware;
import iwish.client.core.navigation.Navigator;
import iwish.client.core.navigation.Screen;
import iwish.client.core.presentation.AvatarView;
import iwish.client.core.presentation.ResponsiveLayout;
import iwish.client.features.chat.application.ChatValidator;
import iwish.common.chat.ChatMessage;
import iwish.common.chat.ChatRoom;
import iwish.common.chat.ChatRoomType;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextArea;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.HBox;

public final class ChatRoomController implements NavigationAware<ChatRoomArgs> {
    private final Navigator navigator;
    private final ChatValidator validator = new ChatValidator();
    private final ChatRoomState state = new ChatRoomState();

    @FXML
    private Label breadcrumbLabel;

    @FXML
    private AvatarView headerAvatarView;

    @FXML
    private Label titleLabel;

    @FXML
    private Label presenceLabel;

    @FXML
    private HBox noticeBox;

    @FXML
    private Label noticeTitleLabel;

    @FXML
    private Label noticeTextLabel;

    @FXML
    private Label secretPill;

    @FXML
    private ListView<ChatMessage> messageList;

    @FXML
    private Label emptyLabel;

    @FXML
    private TextArea messageInput;

    @FXML
    private Label counterLabel;

    @FXML
    private Label errorLabel;

    @FXML
    private Button sendButton;

    public ChatRoomController() {
        this(null);
    }

    public ChatRoomController(Navigator navigator) {
        this.navigator = navigator;
    }

    @FXML
    private void initialize() {
        headerAvatarView.setSize(ResponsiveLayout.AVATAR_MEDIUM);
        titleLabel.textProperty().bind(state.titleProperty());
        errorLabel.textProperty().bind(state.errorProperty());
        messageInput.textProperty().bindBidirectional(state.draftProperty());
        sendButton.disableProperty().bind(state.busyProperty());

        messageList.setItems(state.getMessages());
        messageList.setPlaceholder(emptyLabel);
        useCellsFor(0);

        state.draftProperty().addListener((obs, oldText, newText) -> {
            updateCounter(newText);
            state.errorProperty().set("");
        });
        updateCounter("");

        messageInput.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ENTER && !event.isShiftDown()) {
                event.consume();
                onSendButtonClicked();
            }
        });
    }

    @Override
    public void onNavigated(ChatRoomArgs args) {
        if (args == null) {
            if (navigator != null) {
                Platform.runLater(() -> navigator.show(Screen.CHAT_LIST));
            }
            return;
        }
        headerAvatarView.setAvatar(args.getFriendAvatar(), args.getFriendName());

        if (args.getRoomType() == ChatRoomType.GIFT_SECRET) {
            int wishId = args.getWishItemId() != null ? args.getWishItemId() : 1;
            ChatRoom room = new ChatRoom(2000 + wishId, ChatRoomType.GIFT_SECRET, null, wishId);
            // TODO(server): load secret room membership and history via ChatService.joinSecretChat(wishId).
            open(room, args.getFriendName(), false, ChatMockData.CURRENT_USER_ID,
                    ChatMockData.names(), ChatMockData.secretHistory());
        } else {
            int roomId = 1000 + Math.abs(args.getFriendId());
            ChatRoom room = new ChatRoom(roomId, ChatRoomType.DIRECT, args.getFriendId(), null);
            // TODO(server): load direct room history via ChatService.openDirectChat(args.getFriendId()).
            List<ChatMessage> sampleHistory = List.of(
                    new ChatMessage(roomId * 10L + 1, roomId, args.getFriendId(),
                            "Hi! Ready to plan the next surprise gift?",
                            Instant.now().minus(12, ChronoUnit.MINUTES), false));
            open(room, args.getFriendName(), true, ChatMockData.CURRENT_USER_ID,
                    Map.of(args.getFriendId(), args.getFriendName()), sampleHistory);
        }
    }

    public void open(ChatRoom room, String title, boolean online, int currentUserId,
                     Map<Integer, String> memberNames, List<ChatMessage> history) {
        state.currentUserIdProperty().set(currentUserId);
        state.setMemberNames(memberNames);
        state.roomProperty().set(room);
        state.titleProperty().set(title);
        state.onlineProperty().set(online);
        useCellsFor(currentUserId);

        boolean secret = room.getType() == ChatRoomType.GIFT_SECRET;
        breadcrumbLabel.setText(secret ? "i-Wish Desktop / Chats / Secret Gift Chat" : "i-Wish Desktop / Chats / " + title);
        secretPill.setVisible(secret);
        secretPill.setManaged(secret);
        noticeBox.getStyleClass().setAll(secret ? "chat-notice-secret" : "chat-notice");
        presenceLabel.getStyleClass().setAll("presence-line");
        if (secret) {
            presenceLabel.setText("Secret Gift Chat • " + memberNames.size() + " contributors");
            noticeTitleLabel.setText("Secret Gift Chat – Hidden from the wish owner");
            noticeTextLabel.setText("Messages here are completely invisible to the wish owner.");
        } else {
            presenceLabel.setText(online ? "● Online" : "● Offline");
            if (!online) {
                presenceLabel.getStyleClass().add("presence-line-offline");
            }
            noticeTitleLabel.setText("Direct message • Only you and " + title + " can see this conversation.");
            noticeTextLabel.setText("");
        }
        noticeTextLabel.setVisible(secret);
        noticeTextLabel.setManaged(secret);

        state.getMessages().setAll(history);
        scrollToBottom();
    }

    public void onMessageReceived(ChatMessage message) {
        if (state.addMessage(message)) {
            scrollToBottom();
        }
    }

    @FXML
    private void onSendButtonClicked() {
        ChatRoom room = state.roomProperty().get();
        if (room == null) {
            return;
        }
        String error = validator.validateMessage(state.draftProperty().get());
        if (error != null) {
            state.errorProperty().set(error);
            return;
        }
        String body = validator.normalize(state.draftProperty().get());

        // TODO(server): send via ChatService.sendMessage(room.getRoomId(), body).
        ChatMessage sent = new ChatMessage(System.nanoTime(), room.getRoomId(),
                state.currentUserIdProperty().get(), body, Instant.now(), false);
        state.addMessage(sent);
        state.draftProperty().set("");
        scrollToBottom();
    }

    @FXML
    private void onBackButtonClicked() {
        if (navigator != null && !navigator.back()) {
            navigator.show(Screen.CHAT_LIST);
        }
    }

    private void useCellsFor(int currentUserId) {
        messageList.setCellFactory(list -> new MessageCell(currentUserId, state::nameOf));
    }

    private void updateCounter(String text) {
        int remaining = validator.remainingCharacters(text);
        counterLabel.setText(remaining + " characters left");
        counterLabel.getStyleClass().remove("chat-counter-error");
        if (remaining < 0) {
            counterLabel.getStyleClass().add("chat-counter-error");
        }
    }

    private void scrollToBottom() {
        if (!state.getMessages().isEmpty()) {
            messageList.scrollTo(state.getMessages().size() - 1);
        }
    }
}
