package iwish.client.features.notification.presentation;

import iwish.client.core.event.EventBus;
import iwish.client.core.navigation.BackgroundTask;
import iwish.client.core.navigation.ChatRoomArgs;
import iwish.client.core.navigation.Navigator;
import iwish.client.core.navigation.Screen;
import iwish.client.core.navigation.ScreenLifecycle;
import iwish.client.core.navigation.VideoScreenArgs;
import iwish.client.features.chat.application.ChatService;
import iwish.client.features.friends.application.Friend;
import iwish.client.features.friends.application.FriendsService;
import iwish.client.features.notification.application.NotificationService;
import iwish.common.chat.ChatMessage;
import iwish.common.chat.ChatRoomSummary;
import iwish.common.notification.Notification;
import iwish.common.protocol.Event;
import iwish.common.protocol.MessageType;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.function.Consumer;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.ToggleButton;

public final class NotificationsController implements ScreenLifecycle {
    private final Navigator navigator;
    private final NotificationService notificationService;
    private final EventBus eventBus;
    private final ChatService chatService;
    private final FriendsService friendsService;
    private final NotificationsState state = new NotificationsState();
    private Runnable notificationReceivedUnsub;
    private Runnable chatMessageUnsub;

    // Chat entries are rebuilt from the unread counts, one per direct chat. Keys are friend user ids.
    private final Map<Integer, Friend> friendsById = new HashMap<>();
    private final Map<Integer, Integer> roomByFriend = new HashMap<>();
    private final Map<Integer, Integer> unreadByFriend = new HashMap<>();

    @FXML
    private ListView<Notification> notificationList;

    @FXML
    private Label unreadLabel;

    @FXML
    private Label emptyLabel;

    @FXML
    private Label errorLabel;

    @FXML
    private Label infoLabel;

    @FXML
    private Button markAllButton;

    @FXML
    private ToggleButton unreadOnlyToggle;

    /** Without the chat and friends services the screen works as before, with no chat entries. */
    public NotificationsController(Navigator navigator, NotificationService notificationService, EventBus eventBus) {
        this(navigator, notificationService, eventBus, null, null);
    }

    public NotificationsController(Navigator navigator, NotificationService notificationService, EventBus eventBus,
                                   ChatService chatService, FriendsService friendsService) {
        this.navigator = navigator;
        this.notificationService = notificationService;
        this.eventBus = eventBus;
        this.chatService = chatService;
        this.friendsService = friendsService;
    }

    @FXML
    private void initialize() {
        notificationList.setItems(state.getVisibleNotifications());
        notificationList.setCellFactory(list -> new NotificationCell(this::markRead, this::openAction));
        notificationList.setPlaceholder(emptyLabel);
        errorLabel.textProperty().bind(state.errorProperty());
        unreadOnlyToggle.selectedProperty().bindBidirectional(state.unreadOnlyProperty());

        state.unreadCountProperty().addListener((obs, oldCount, newCount) -> showUnread(newCount.intValue()));

        showUnread(state.unreadCountProperty().get());
        subscribeToNewNotifications();
        loadNotifications();
    }

    @Override
    public void onLeave() {
        if (notificationReceivedUnsub != null) {
            notificationReceivedUnsub.run();
            notificationReceivedUnsub = null;
        }
        if (chatMessageUnsub != null) {
            chatMessageUnsub.run();
            chatMessageUnsub = null;
        }
    }

    private boolean chatEnabled() {
        return chatService != null && friendsService != null;
    }

    private void subscribeToNewNotifications() {
        onLeave();
        if (eventBus == null) {
            return;
        }
        notificationReceivedUnsub = eventBus.subscribe(MessageType.EVENT_NOTIFICATION_RECEIVED, new Consumer<Event>() {
            @Override
            public void accept(Event event) {
                if (!(event.getPayload() instanceof Notification notification)) {
                    return;
                }
                Platform.runLater(new Runnable() {
                    @Override
                    public void run() {
                        state.addNotification(notification);
                    }
                });
            }
        });
        if (!chatEnabled()) {
            return;
        }
        // A new chat message arrives while this screen is open: update that chat's single entry.
        chatMessageUnsub = eventBus.subscribe(MessageType.EVENT_CHAT_MESSAGE_RECEIVED, new Consumer<Event>() {
            @Override
            public void accept(Event event) {
                if (!(event.getPayload() instanceof ChatMessage message)) {
                    return;
                }
                Platform.runLater(new Runnable() {
                    @Override
                    public void run() {
                        onChatMessage(message);
                    }
                });
            }
        });
    }

    private void onChatMessage(ChatMessage message) {
        Integer friendId = null;
        for (Map.Entry<Integer, Integer> room : roomByFriend.entrySet()) {
            if (room.getValue() == message.getRoomId()) {
                friendId = room.getKey();
                break;
            }
        }
        if (friendId == null) {
            // A chat this screen has not seen yet (or a secret room): ask the server again.
            reloadChatEntries();
            return;
        }
        int unread = unreadByFriend.merge(friendId, 1, Integer::sum);
        showChatEntry(friendId, message.getRoomId(), unread);
    }

    private void showChatEntry(int friendId, int roomId, int unread) {
        Friend friend = friendsById.get(friendId);
        String name = friend == null ? null : friend.displayName();
        state.upsertTop(ChatNotificationItems.of(friendId, roomId, name, unread));
    }

    private void loadNotifications() {
        state.errorProperty().set("");
        BackgroundTask.run("notifications-load",
                new Callable<Loaded>() {
                    @Override
                    public Loaded call() {
                        List<Notification> saved = notificationService.listNotifications();
                        return new Loaded(saved, chatEnabled() ? loadChatPart() : null);
                    }
                },
                new Consumer<Loaded>() {
                    @Override
                    public void accept(Loaded loaded) {
                        state.setNotifications(loaded.saved);
                        if (loaded.chat != null) {
                            applyChatPart(loaded.chat);
                        }
                    }
                },
                new Consumer<Throwable>() {
                    @Override
                    public void accept(Throwable failure) {
                        state.errorProperty().set(messageOf(failure));
                    }
                });
    }

    private void reloadChatEntries() {
        if (!chatEnabled()) {
            return;
        }
        BackgroundTask.run("notifications-chat-reload",
                new Callable<ChatPart>() {
                    @Override
                    public ChatPart call() {
                        return loadChatPart();
                    }
                },
                new Consumer<ChatPart>() {
                    @Override
                    public void accept(ChatPart chat) {
                        applyChatPart(chat);
                    }
                },
                new Consumer<Throwable>() {
                    @Override
                    public void accept(Throwable failure) {
                        // The saved notifications are still fine; only the chat lines are out of date.
                    }
                });
    }

    /** Runs off the FX thread. A failure here must not hide the saved notifications, so it gives an empty result. */
    private ChatPart loadChatPart() {
        try {
            return new ChatPart(chatService.listRoomSummaries(), friendsService.listFriends());
        } catch (RuntimeException failure) {
            return new ChatPart(new ArrayList<ChatRoomSummary>(), new ArrayList<Friend>());
        }
    }

    private void applyChatPart(ChatPart chat) {
        friendsById.clear();
        roomByFriend.clear();
        unreadByFriend.clear();
        for (Friend friend : chat.friends) {
            friendsById.put(friend.userId(), friend);
        }
        state.removeChatItems();
        for (ChatRoomSummary summary : chat.summaries) {
            int friendId = summary.getOtherUserId();
            roomByFriend.put(friendId, summary.getRoomId());
            if (summary.getUnreadCount() > 0 && friendsById.containsKey(friendId)) {
                unreadByFriend.put(friendId, summary.getUnreadCount());
                showChatEntry(friendId, summary.getRoomId(), summary.getUnreadCount());
            }
        }
    }

    private void markRead(Notification notification) {
        if (notification == null || notification.isRead()) {
            return;
        }
        if (ChatNotificationItems.isChat(notification)) {
            dismissChatEntry(notification);
            return;
        }
        final long notificationId = notification.getNotificationId();
        BackgroundTask.run("notifications-mark-read",
                new Callable<Boolean>() {
                    @Override
                    public Boolean call() {
                        return notificationService.markRead(notificationId);
                    }
                },
                new Consumer<Boolean>() {
                    @Override
                    public void accept(Boolean changed) {
                        state.markRead(notificationId);
                    }
                },
                new Consumer<Throwable>() {
                    @Override
                    public void accept(Throwable failure) {
                        state.errorProperty().set(messageOf(failure));
                    }
                });
    }

    /** Removes a chat line and tells the server that room is read, so its unread count goes to 0. */
    private void dismissChatEntry(Notification entry) {
        state.removeById(entry.getNotificationId());
        unreadByFriend.remove(ChatNotificationItems.friendIdOf(entry));
        if (chatService == null || entry.getRelatedId() == null) {
            return;
        }
        final int roomId = entry.getRelatedId().intValue();
        BackgroundTask.run("notifications-chat-mark-read",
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
                        // Not critical: the chat is marked read when it is opened.
                    }
                });
    }

    @FXML
    private void onMarkAllButtonClicked() {
        markAllButton.setDisable(true);
        BackgroundTask.run("notifications-mark-all-read",
                new Callable<Integer>() {
                    @Override
                    public Integer call() {
                        return notificationService.markAllRead();
                    }
                },
                new Consumer<Integer>() {
                    @Override
                    public void accept(Integer changed) {
                        for (Notification chatEntry : state.chatItems()) {
                            dismissChatEntry(chatEntry);
                        }
                        state.markAllRead();
                        showUnread(state.unreadCountProperty().get());
                    }
                },
                new Consumer<Throwable>() {
                    @Override
                    public void accept(Throwable failure) {
                        showUnread(state.unreadCountProperty().get());
                        state.errorProperty().set(messageOf(failure));
                    }
                });
    }

    private void openAction(Notification notification) {
        if (notification == null || navigator == null) {
            return;
        }
        if (ChatNotificationItems.isChat(notification)) {
            openChat(notification);
            return;
        }
        markRead(notification);
        String type = notification.getType() == null ? "" : notification.getType();
        switch (type) {
            case "FRIEND_REQUEST":
                navigator.navigateTo(Screen.FRIEND_REQUESTS, null);
                break;
            case "FRIEND_ACCEPTED":
                navigator.navigateTo(Screen.FRIENDS, null);
                break;
            case "GIFT_COMPLETED":
                if (notification.getRelatedId() != null) {
                    navigator.navigateTo(Screen.SEND_VIDEO,
                            VideoScreenArgs.forCompletion(
                                    notification.getRelatedId().intValue(), notification.getMessage()));
                } else {
                    infoLabel.setText("Open your friend's wish list to send the gift video.");
                    infoLabel.setVisible(true);
                    infoLabel.setManaged(true);
                }
                break;
            case "GIFT_RECEIVED":
                if (notification.getRelatedId() != null) {
                    navigator.navigateTo(Screen.VIDEO_PLAYER,
                            VideoScreenArgs.forCompletion(
                                    notification.getRelatedId().intValue(), notification.getMessage()));
                } else {
                    navigator.navigateTo(Screen.WISHLIST, null);
                }
                break;
            default:
                infoLabel.setText(NotificationCell.actionFor(type) + " is not available yet.");
                infoLabel.setVisible(true);
                infoLabel.setManaged(true);
                break;
        }
    }

    /** Opens the direct chat of this entry. The chat screen marks the room read itself. */
    private void openChat(Notification entry) {
        int friendId = ChatNotificationItems.friendIdOf(entry);
        Friend friend = friendsById.get(friendId);
        state.removeById(entry.getNotificationId());
        unreadByFriend.remove(friendId);
        if (friend == null) {
            navigator.navigateTo(Screen.CHAT_LIST, null);
            return;
        }
        navigator.navigateTo(Screen.CHAT_ROOM,
                ChatRoomArgs.direct(friend.userId(), friend.displayName(), friend.avatar()));
    }

    private static String messageOf(Throwable failure) {
        if (failure != null && failure.getMessage() != null && !failure.getMessage().isBlank()) {
            return failure.getMessage();
        }
        return NotificationService.MSG_SERVER_ERROR;
    }

    private void showUnread(int count) {
        unreadLabel.setText(count == 0 ? "You're all caught up • Newest first" : count + " unread • Newest first");
        markAllButton.setDisable(count == 0);
    }

    private static final class ChatPart {
        private final List<ChatRoomSummary> summaries;
        private final List<Friend> friends;

        private ChatPart(List<ChatRoomSummary> summaries, List<Friend> friends) {
            this.summaries = summaries;
            this.friends = friends;
        }
    }

    private static final class Loaded {
        private final List<Notification> saved;
        private final ChatPart chat;

        private Loaded(List<Notification> saved, ChatPart chat) {
            this.saved = saved;
            this.chat = chat;
        }
    }
}
