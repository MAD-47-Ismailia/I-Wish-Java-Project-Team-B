package iwish.client.core.navigation;

/**
 * Application screens and their absolute FXML classpath locations.
 */
public enum Screen {
    LOGIN("/iwish/client/features/auth/presentation/LoginView.fxml"),
    REGISTER("/iwish/client/features/auth/presentation/RegisterView.fxml"),
    CHAT_LIST("/iwish/client/features/chat/presentation/ChatListView.fxml"),
    CHAT_ROOM("/iwish/client/features/chat/presentation/ChatRoomView.fxml"),
    NOTIFICATIONS("/iwish/client/features/notification/presentation/NotificationsView.fxml");

    private final String fxmlPath;

    Screen(String fxmlPath) {
        this.fxmlPath = fxmlPath;
    }

    public String getFxmlPath() {
        return fxmlPath;
    }
}
