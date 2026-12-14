package iwish.client.features.chat.presentation;

import iwish.client.core.event.EventBus;
import iwish.client.core.navigation.BackgroundTask;
import iwish.client.core.navigation.ChatRoomArgs;
import iwish.client.core.navigation.Navigator;
import iwish.client.core.navigation.Screen;
import iwish.client.core.navigation.ScreenLifecycle;
import iwish.client.core.presentation.AvatarView;
import iwish.client.core.presentation.ResponsiveLayout;
import iwish.client.features.chat.application.ChatService;
import iwish.client.features.friends.application.Friend;
import iwish.client.features.friends.application.FriendsService;
import iwish.common.chat.ChatMessage;
import iwish.common.chat.ChatRoomSummary;
import iwish.common.chat.PresenceChange;
import iwish.common.protocol.Event;
import iwish.common.protocol.MessageType;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.function.Consumer;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

public final class ChatListController implements ScreenLifecycle {
    private final Navigator navigator;
    private final FriendsService friendsService;
    private final ChatService chatService;
    private final EventBus eventBus;
    private Runnable messageReceivedUnsub;
    private Runnable presenceChangedUnsub;
    private final ChatListState state = new ChatListState();

    @FXML
    private TextField searchField;

    @FXML
    private ListView<ChatContact> contactList;

    @FXML
    private Label emptyLabel;

    @FXML
    private Label onlineCountLabel;

    @FXML
    private Label statusLabel;

    @FXML
    private Button openChatButton;

    public ChatListController(Navigator navigator, FriendsService friendsService,
                              ChatService chatService, EventBus eventBus) {
        this.navigator = navigator;
        this.friendsService = friendsService;
        this.chatService = chatService;
        this.eventBus = eventBus;
    }

    @FXML
    private void onBackButtonClicked(ActionEvent event) {
        if (navigator != null && !navigator.back()) {
            navigator.show(Screen.HOME);
        }
    }

    @FXML
    private void initialize() {
        searchField.textProperty().bindBidirectional(state.searchTextProperty());
        statusLabel.textProperty().bind(state.errorProperty());

        contactList.setItems(state.getVisibleContacts());
        contactList.setCellFactory(list -> new ContactCell());
        contactList.setPlaceholder(emptyLabel);

        if (openChatButton != null) {
            openChatButton.disableProperty().bind(contactList.getSelectionModel().selectedItemProperty().isNull());
        }

        contactList.setOnMouseClicked(event -> {
            if (event.getButton() == MouseButton.PRIMARY && event.getClickCount() == 2) {
                openSelectedChat();
            }
        });
        contactList.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ENTER) {
                openSelectedChat();
            }
        });

        subscribeToNewMessages();
        loadContacts();
    }

    @Override
    public void onLeave() {
        if (messageReceivedUnsub != null) {
            messageReceivedUnsub.run();
            messageReceivedUnsub = null;
        }
        if (presenceChangedUnsub != null) {
            presenceChangedUnsub.run();
            presenceChangedUnsub = null;
        }
    }

    private void subscribeToNewMessages() {
        onLeave();
        if (eventBus == null) {
            return;
        }
        messageReceivedUnsub = eventBus.subscribe(MessageType.EVENT_CHAT_MESSAGE_RECEIVED, new Consumer<Event>() {
            @Override
            public void accept(Event event) {
                if (!(event.getPayload() instanceof ChatMessage message)) {
                    return;
                }
                Platform.runLater(new Runnable() {
                    @Override
                    public void run() {
                        state.addUnread(message.getSenderId());
                    }
                });
            }
        });
        presenceChangedUnsub = eventBus.subscribe(MessageType.EVENT_PRESENCE_CHANGED, new Consumer<Event>() {
            @Override
            public void accept(Event event) {
                if (!(event.getPayload() instanceof PresenceChange change)) {
                    return;
                }
                Platform.runLater(new Runnable() {
                    @Override
                    public void run() {
                        state.setOnline(change.getUserId(), change.isOnline());
                        onlineCountLabel.setText(state.onlineCount() + " Online");
                    }
                });
            }
        });
    }

    private void loadContacts() {
        state.busyProperty().set(true);
        state.errorProperty().set("");
        BackgroundTask.run("chat-load-contacts",
                new Callable<List<ChatContact>>() {
                    @Override
                    public List<ChatContact> call() {
                        Map<Integer, ChatRoomSummary> byFriend = new HashMap<>();
                        try {
                            for (ChatRoomSummary summary : chatService.listRoomSummaries()) {
                                byFriend.put(summary.getOtherUserId(), summary);
                            }
                        } catch (RuntimeException e) {
                            // Without the server's numbers the list still works: friends only.
                            byFriend.clear();
                        }
                        List<ChatContact> contacts = new ArrayList<>();
                        for (Friend friend : friendsService.listFriends()) {
                            ChatRoomSummary summary = byFriend.get(friend.userId());
                            boolean online = summary == null ? friend.online() : summary.isOnline();
                            int unread = summary == null ? 0 : summary.getUnreadCount();
                            contacts.add(new ChatContact(friend.userId(), friend.displayName(),
                                    online, friend.avatar(), unread));
                        }
                        return contacts;
                    }
                },
                new Consumer<List<ChatContact>>() {
                    @Override
                    public void accept(List<ChatContact> contacts) {
                        state.busyProperty().set(false);
                        state.setContacts(contacts);
                        onlineCountLabel.setText(state.onlineCount() + " Online");
                    }
                },
                new Consumer<Throwable>() {
                    @Override
                    public void accept(Throwable failure) {
                        state.busyProperty().set(false);
                        String message = failure == null ? null : failure.getMessage();
                        state.errorProperty().set(message == null || message.isBlank()
                                ? "Could not load your friends. Please try again." : message);
                    }
                });
    }

    @FXML
    private void onOpenChatButtonClicked(ActionEvent event) {
        openSelectedChat();
    }

    private void openSelectedChat() {
        ChatContact contact = contactList.getSelectionModel().getSelectedItem();
        if (contact == null || navigator == null) {
            return;
        }
        navigator.navigateTo(Screen.CHAT_ROOM, ChatRoomArgs.direct(
                contact.friendId(), contact.displayName(), contact.avatar()));
    }

    private static final class ContactCell extends ListCell<ChatContact> {
        @Override
        protected void updateItem(ChatContact contact, boolean empty) {
            super.updateItem(contact, empty);
            if (empty || contact == null) {
                setText(null);
                setGraphic(null);
                return;
            }
            AvatarView avatar = new AvatarView(ResponsiveLayout.AVATAR_MEDIUM);
            avatar.setAvatar(contact.avatar(), contact.displayName());
            Label dot = new Label();
            dot.getStyleClass().add(contact.online() ? "presence-dot-online" : "presence-dot-offline");
            StackPane avatarWithDot = new StackPane(avatar, dot);
            StackPane.setAlignment(dot, Pos.BOTTOM_RIGHT);

            Label name = new Label(contact.displayName());
            name.getStyleClass().add("contact-name");
            Label presence = new Label(contact.online() ? "Online" : "Offline");
            presence.getStyleClass().add("contact-presence");

            Region grow = new Region();
            HBox.setHgrow(grow, Priority.ALWAYS);
            HBox row = new HBox(avatarWithDot, new VBox(2, name, presence), grow);
            if (contact.unreadCount() > 0) {
                Label badge = new Label(contact.unreadCount() > 99 ? "99+" : String.valueOf(contact.unreadCount()));
                badge.setStyle("-fx-background-color: #e5484d; -fx-text-fill: white; -fx-font-weight: bold;"
                        + " -fx-background-radius: 10; -fx-padding: 1 7 1 7;");
                row.getChildren().add(badge);
            }
            row.setAlignment(Pos.CENTER_LEFT);
            row.getStyleClass().add("contact-row");
            setText(null);
            setGraphic(row);
        }
    }
}
