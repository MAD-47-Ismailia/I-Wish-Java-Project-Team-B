package iwish.client.features.chat.presentation;

import iwish.client.core.navigation.ChatRoomArgs;
import iwish.client.core.navigation.Navigator;
import iwish.client.core.navigation.Screen;
import iwish.client.core.presentation.AvatarView;
import iwish.client.core.presentation.ResponsiveLayout;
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
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

public final class ChatListController {
    private final Navigator navigator;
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

    public ChatListController() {
        this(null);
    }

    public ChatListController(Navigator navigator) {
        this.navigator = navigator;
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

        // TODO(server): load friend chat contacts from server ChatService / FriendsService.
        state.setContacts(ChatMockData.contacts());
        onlineCountLabel.setText(state.onlineCount() + " Online");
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

            HBox row = new HBox(avatarWithDot, new VBox(2, name, presence));
            row.setAlignment(Pos.CENTER_LEFT);
            row.getStyleClass().add("contact-row");
            setText(null);
            setGraphic(row);
        }
    }
}
