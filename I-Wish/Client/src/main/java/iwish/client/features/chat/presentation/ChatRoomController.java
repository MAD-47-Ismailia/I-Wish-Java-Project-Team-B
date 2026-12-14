package iwish.client.features.chat.presentation;

import iwish.client.core.event.EventBus;
import iwish.client.core.navigation.BackgroundTask;
import iwish.client.core.navigation.ChatRoomArgs;
import iwish.client.core.navigation.NavigationAware;
import iwish.client.core.navigation.Navigator;
import iwish.client.core.navigation.Screen;
import iwish.client.core.navigation.ScreenLifecycle;
import iwish.client.core.network.ServiceException;
import iwish.client.core.presentation.AvatarView;
import iwish.client.core.presentation.ResponsiveLayout;
import iwish.client.features.chat.application.ChatService;
import iwish.client.features.chat.application.ChatValidator;
import iwish.common.chat.ChatMessage;
import iwish.common.chat.ChatRoom;
import iwish.common.chat.ChatRoomType;
import iwish.common.chat.MessageDeletedEvent;
import iwish.common.protocol.ErrorCode;
import iwish.common.protocol.Event;
import iwish.common.protocol.MessageType;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.function.Consumer;
import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.beans.binding.BooleanBinding;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextArea;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.HBox;

public final class ChatRoomController implements NavigationAware<ChatRoomArgs>, ScreenLifecycle {
    private final Navigator navigator;
    private final ChatService chatService;
    private final EventBus eventBus;
    private final ChatValidator validator = new ChatValidator();
    private final ChatRoomState state = new ChatRoomState();
    private Runnable messageReceivedUnsub;
    private Runnable messageDeletedUnsub;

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
    private Button loadOlderButton;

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

    @FXML
    private Button deleteMessageButton;

    @FXML
    private Button deleteChatButton;

    @FXML
    private Button leaveButton;

    public ChatRoomController(Navigator navigator, ChatService chatService, EventBus eventBus) {
        this.navigator = navigator;
        this.chatService = chatService;
        this.eventBus = eventBus;
    }

    @FXML
    private void initialize() {
        headerAvatarView.setSize(ResponsiveLayout.AVATAR_MEDIUM);
        titleLabel.textProperty().bind(state.titleProperty());
        errorLabel.textProperty().bind(state.errorProperty());
        messageInput.textProperty().bindBidirectional(state.draftProperty());
        sendButton.disableProperty().bind(state.busyProperty().or(state.readOnlyProperty()));
        messageInput.disableProperty().bind(state.readOnlyProperty());
        BooleanBinding secretRoom = Bindings.createBooleanBinding(
                () -> state.roomProperty().get() != null
                        && state.roomProperty().get().getType() == ChatRoomType.GIFT_SECRET,
                state.roomProperty());
        leaveButton.visibleProperty().bind(secretRoom);
        leaveButton.managedProperty().bind(secretRoom);
        leaveButton.disableProperty().bind(state.busyProperty());
        state.readOnlyProperty().addListener((obs, was, now) -> applyReadOnlyTexts());
        deleteMessageButton.disableProperty().bind(Bindings.createBooleanBinding(
                () -> !canDelete(messageList.getSelectionModel().getSelectedItem()),
                messageList.getSelectionModel().selectedItemProperty(),
                state.currentUserIdProperty(), state.busyProperty()));
        deleteChatButton.disableProperty().bind(Bindings.createBooleanBinding(
                () -> state.roomProperty().get() == null || state.busyProperty().get(),
                state.roomProperty(), state.busyProperty()));
        loadOlderButton.visibleProperty().bind(state.hasOlderProperty());
        loadOlderButton.managedProperty().bind(state.hasOlderProperty());
        loadOlderButton.disableProperty().bind(state.loadingOlderProperty());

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
        state.titleProperty().set(args.getFriendName());
        subscribeToNewMessages();
        loadRoom(args);
    }

    @Override
    public void onLeave() {
        if (messageReceivedUnsub != null) {
            messageReceivedUnsub.run();
            messageReceivedUnsub = null;
        }
        if (messageDeletedUnsub != null) {
            messageDeletedUnsub.run();
            messageDeletedUnsub = null;
        }
    }

    private void loadRoom(ChatRoomArgs args) {
        final ChatRoomArgs roomArgs = args;
        final int currentUserId = chatService.currentUserId();
        state.busyProperty().set(true);
        state.errorProperty().set("");

        BackgroundTask.run("chat-open-room",
                new Callable<LoadedRoom>() {
                    @Override
                    public LoadedRoom call() {
                        ChatRoom room;
                        if (roomArgs.getRoomType() == ChatRoomType.GIFT_SECRET && roomArgs.getWishItemId() != null) {
                            room = chatService.joinSecretChat(roomArgs.getWishItemId());
                        } else {
                            room = chatService.openDirectChat(roomArgs.getFriendId());
                        }
                        List<ChatMessage> history = chatService.listMessages(room.getRoomId(), null);
                        return new LoadedRoom(room, history);
                    }
                },
                new Consumer<LoadedRoom>() {
                    @Override
                    public void accept(LoadedRoom loaded) {
                        state.busyProperty().set(false);
                        Map<Integer, String> names = namesFor(loaded.room, currentUserId);
                        if (loaded.room.getType() == ChatRoomType.DIRECT && !names.containsKey(roomArgs.getFriendId())) {
                            names.put(roomArgs.getFriendId(), roomArgs.getFriendName());
                        }
                        open(loaded.room, roomArgs.getFriendName(), currentUserId, names, loaded.history);
                        markRoomRead(loaded.room.getRoomId());
                        state.hasOlderProperty().set(loaded.history.size() >= ChatService.PAGE_SIZE);
                    }
                },
                new Consumer<Throwable>() {
                    @Override
                    public void accept(Throwable failure) {
                        state.busyProperty().set(false);
                        state.errorProperty().set(messageOf(failure));
                    }
                });
    }

    private void subscribeToNewMessages() {
        onLeave();
        messageReceivedUnsub = eventBus.subscribe(MessageType.EVENT_CHAT_MESSAGE_RECEIVED, new Consumer<Event>() {
            @Override
            public void accept(Event event) {
                if (!(event.getPayload() instanceof ChatMessage message)) {
                    return;
                }
                Platform.runLater(new Runnable() {
                    @Override
                    public void run() {
                        onMessageReceived(message);
                    }
                });
            }
        });
        // The other side deleted one of their messages: show it as deleted here without a reload.
        messageDeletedUnsub = eventBus.subscribe(MessageType.EVENT_CHAT_MESSAGE_DELETED, new Consumer<Event>() {
            @Override
            public void accept(Event event) {
                if (!(event.getPayload() instanceof MessageDeletedEvent deleted)) {
                    return;
                }
                Platform.runLater(new Runnable() {
                    @Override
                    public void run() {
                        state.markDeleted(deleted.getRoomId(), deleted.getMessageId());
                    }
                });
            }
        });
    }

    public void open(ChatRoom room, String title, int currentUserId,
                     Map<Integer, String> memberNames, List<ChatMessage> history) {
        state.currentUserIdProperty().set(currentUserId);
        state.setMemberNames(memberNames);
        state.roomProperty().set(room);
        state.titleProperty().set(title);
        useCellsFor(currentUserId);

        boolean secret = room.getType() == ChatRoomType.GIFT_SECRET;
        breadcrumbLabel.setText(secret ? "i-Wish Desktop / Chats / Secret Gift Chat" : "i-Wish Desktop / Chats / " + title);
        secretPill.setVisible(secret);
        secretPill.setManaged(secret);
        noticeBox.getStyleClass().setAll(secret ? "chat-notice-secret" : "chat-notice");
        presenceLabel.getStyleClass().setAll("presence-line");
        if (secret) {
            presenceLabel.setText("Secret Gift Chat • Contributors only");
            noticeTitleLabel.setText("Secret Gift Chat – Hidden from the wish owner");
            noticeTextLabel.setText("Messages here are completely invisible to the wish owner.");
        } else {
            presenceLabel.setText("Direct message");
            noticeTitleLabel.setText("Direct message • Only you and " + title + " can see this conversation.");
            noticeTextLabel.setText("");
        }
        noticeTextLabel.setVisible(secret);
        noticeTextLabel.setManaged(secret);
        state.readOnlyProperty().set(room.isReadOnly());
        applyReadOnlyTexts();

        state.getMessages().setAll(history);
        scrollToBottom();
    }

    /** Read-only (gift bought): say so in the header and in the empty input, instead of leaving it silently locked. */
    private void applyReadOnlyTexts() {
        ChatRoom room = state.roomProperty().get();
        if (room == null || room.getType() != ChatRoomType.GIFT_SECRET) {
            return;
        }
        boolean readOnly = state.readOnlyProperty().get();
        presenceLabel.setText(readOnly
                ? "Secret Gift Chat • Read only"
                : "Secret Gift Chat • Contributors only");
        noticeTextLabel.setText(readOnly
                ? ChatService.MSG_ROOM_READ_ONLY
                : "Messages here are completely invisible to the wish owner.");
        messageInput.setPromptText(readOnly ? "This chat is read-only" : "Write a message...");
    }

    public void onMessageReceived(ChatMessage message) {
        if (state.addMessage(message)) {
            scrollToBottom();
            ChatRoom room = state.roomProperty().get();
            markRoomRead(room.getRoomId());
            if (room.getType() == ChatRoomType.GIFT_SECRET && !state.knowsMember(message.getSenderId())) {
                refreshSecretMemberNames(room);
            }
        }
    }

    @FXML
    private void onLoadOlderButtonClicked() {
        ChatRoom room = state.roomProperty().get();
        final Long before = state.oldestMessageId();
        if (room == null || before == null || state.loadingOlderProperty().get()) {
            return;
        }
        final int roomId = room.getRoomId();
        state.loadingOlderProperty().set(true);

        BackgroundTask.run("chat-load-older",
                new Callable<List<ChatMessage>>() {
                    @Override
                    public List<ChatMessage> call() {
                        return chatService.listMessages(roomId, before);
                    }
                },
                new Consumer<List<ChatMessage>>() {
                    @Override
                    public void accept(List<ChatMessage> page) {
                        state.loadingOlderProperty().set(false);
                        int added = state.prependOlder(page);
                        state.hasOlderProperty().set(page.size() >= ChatService.PAGE_SIZE);
                        if (added > 0) {
                            messageList.scrollTo(added);
                        }
                    }
                },
                new Consumer<Throwable>() {
                    @Override
                    public void accept(Throwable failure) {
                        state.loadingOlderProperty().set(false);
                        state.errorProperty().set(messageOf(failure));
                    }
                });
    }

    /** Lets the server know this room is read, so the chat list shows no unread count for it. */
    private void markRoomRead(final int roomId) {
        BackgroundTask.run("chat-mark-read",
                new Callable<Boolean>() {
                    @Override
                    public Boolean call() {
                        chatService.markRoomRead(roomId);
                        return Boolean.TRUE;
                    }
                },
                new Consumer<Boolean>() {
                    @Override
                    public void accept(Boolean done) {
                    }
                },
                new Consumer<Throwable>() {
                    @Override
                    public void accept(Throwable failure) {
                        // Not critical: the count is fixed the next time the room is opened.
                    }
                });
    }

    /** Someone new joined the secret chat: ask the server again for the members' names. */
    private void refreshSecretMemberNames(ChatRoom room) {
        final Integer wishItemId = room.getWishItemId();
        final int currentUserId = state.currentUserIdProperty().get();
        if (wishItemId == null) {
            return;
        }
        BackgroundTask.run("chat-refresh-members",
                new Callable<ChatRoom>() {
                    @Override
                    public ChatRoom call() {
                        return chatService.joinSecretChat(wishItemId);
                    }
                },
                new Consumer<ChatRoom>() {
                    @Override
                    public void accept(ChatRoom refreshed) {
                        state.setMemberNames(namesFor(refreshed, currentUserId));
                        messageList.refresh();
                    }
                },
                new Consumer<Throwable>() {
                    @Override
                    public void accept(Throwable failure) {
                        // Keep the old names; the message itself is already shown.
                    }
                });
    }

    private static Map<Integer, String> namesFor(ChatRoom room, int currentUserId) {
        Map<Integer, String> names = new HashMap<>(room.getMemberNames());
        names.put(currentUserId, "You");
        return names;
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
        final String body = validator.normalize(state.draftProperty().get());
        final int roomId = room.getRoomId();
        state.busyProperty().set(true);

        BackgroundTask.run("chat-send-message",
                new Callable<ChatMessage>() {
                    @Override
                    public ChatMessage call() {
                        return chatService.sendMessage(roomId, body);
                    }
                },
                new Consumer<ChatMessage>() {
                    @Override
                    public void accept(ChatMessage sent) {
                        state.busyProperty().set(false);
                        state.draftProperty().set("");
                        if (state.addMessage(sent)) {
                            scrollToBottom();
                        }
                    }
                },
                new Consumer<Throwable>() {
                    @Override
                    public void accept(Throwable failure) {
                        state.busyProperty().set(false);
                        state.errorProperty().set(messageOf(failure));
                        if (failure instanceof ServiceException serviceFailure
                                && serviceFailure.getErrorCode() == ErrorCode.ROOM_READ_ONLY) {
                            // The gift was bought while this screen was open.
                            state.readOnlyProperty().set(true);
                        }
                    }
                });
    }

    /** Only your own, not yet deleted messages can be deleted. */
    private boolean canDelete(ChatMessage message) {
        return message != null
                && !message.isDeleted()
                && message.getSenderId() == state.currentUserIdProperty().get()
                && !state.busyProperty().get();
    }

    @FXML
    private void onDeleteMessageButtonClicked() {
        final ChatMessage selected = messageList.getSelectionModel().getSelectedItem();
        ChatRoom room = state.roomProperty().get();
        if (room == null || !canDelete(selected)) {
            return;
        }
        if (!confirm("Delete message", "Delete this message?",
                "It will show as deleted for everyone in this chat.")) {
            return;
        }
        final int roomId = room.getRoomId();
        state.busyProperty().set(true);
        BackgroundTask.run("chat-delete-message",
                new Callable<Boolean>() {
                    @Override
                    public Boolean call() {
                        chatService.deleteMessage(roomId, selected.getMessageId());
                        return Boolean.TRUE;
                    }
                },
                new Consumer<Boolean>() {
                    @Override
                    public void accept(Boolean done) {
                        state.busyProperty().set(false);
                        state.markDeleted(selected.getMessageId());
                    }
                },
                new Consumer<Throwable>() {
                    @Override
                    public void accept(Throwable failure) {
                        state.busyProperty().set(false);
                        state.errorProperty().set(messageOf(failure));
                    }
                });
    }

    @FXML
    private void onDeleteChatButtonClicked() {
        ChatRoom room = state.roomProperty().get();
        if (room == null) {
            return;
        }
        if (!confirm("Delete chat", "Delete this chat?",
                "All messages will be removed from your view only. The other person keeps their copy.")) {
            return;
        }
        final int roomId = room.getRoomId();
        state.busyProperty().set(true);
        BackgroundTask.run("chat-delete-chat",
                new Callable<Boolean>() {
                    @Override
                    public Boolean call() {
                        chatService.deleteChat(roomId);
                        return Boolean.TRUE;
                    }
                },
                new Consumer<Boolean>() {
                    @Override
                    public void accept(Boolean done) {
                        state.busyProperty().set(false);
                        state.clearMessages();
                    }
                },
                new Consumer<Throwable>() {
                    @Override
                    public void accept(Throwable failure) {
                        state.busyProperty().set(false);
                        state.errorProperty().set(messageOf(failure));
                    }
                });
    }

    @FXML
    private void onLeaveButtonClicked() {
        ChatRoom room = state.roomProperty().get();
        if (room == null || room.getType() != ChatRoomType.GIFT_SECRET) {
            return;
        }
        ButtonType leaveOnly = new ButtonType("Leave");
        ButtonType leaveAndClear = new ButtonType("Leave and clear my history");
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION,
                "You will stop receiving messages from this secret chat. "
                        + "You can join it again later from the friend's wishlist.",
                leaveOnly, leaveAndClear, ButtonType.CANCEL);
        alert.setTitle("Leave chat");
        alert.setHeaderText("Leave this secret chat?");
        Optional<ButtonType> answer = alert.showAndWait();
        if (answer.isEmpty() || answer.get() == ButtonType.CANCEL) {
            return;
        }
        final boolean clearHistory = answer.get() == leaveAndClear;
        final int roomId = room.getRoomId();
        state.busyProperty().set(true);
        BackgroundTask.run("chat-leave-secret",
                new Callable<Boolean>() {
                    @Override
                    public Boolean call() {
                        chatService.leaveSecretChat(roomId, clearHistory);
                        return Boolean.TRUE;
                    }
                },
                new Consumer<Boolean>() {
                    @Override
                    public void accept(Boolean done) {
                        state.busyProperty().set(false);
                        onBackButtonClicked();
                    }
                },
                new Consumer<Throwable>() {
                    @Override
                    public void accept(Throwable failure) {
                        state.busyProperty().set(false);
                        state.errorProperty().set(messageOf(failure));
                    }
                });
    }

    private static boolean confirm(String title, String header, String text) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, text, ButtonType.OK, ButtonType.CANCEL);
        alert.setTitle(title);
        alert.setHeaderText(header);
        Optional<ButtonType> answer = alert.showAndWait();
        return answer.isPresent() && answer.get() == ButtonType.OK;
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

    private static String messageOf(Throwable failure) {
        if (failure != null && failure.getMessage() != null && !failure.getMessage().isBlank()) {
            return failure.getMessage();
        }
        return ChatService.MSG_SERVER_ERROR;
    }

    private static final class LoadedRoom {
        private final ChatRoom room;
        private final List<ChatMessage> history;

        private LoadedRoom(ChatRoom room, List<ChatMessage> history) {
            this.room = room;
            this.history = history;
        }
    }
}
