package iwish.client.core.navigation;

public enum Screen {
    LOGIN("/iwish/client/features/auth/presentation/LoginView.fxml"),
    REGISTER("/iwish/client/features/auth/presentation/RegisterView.fxml"),
    SESSION_REPLACED("/iwish/client/features/auth/presentation/SessionNoticeView.fxml"),
    CONNECTION_LOST("/iwish/client/features/auth/presentation/SessionNoticeView.fxml"),
    PROFILE("/iwish/client/features/profile/presentation/ProfileView.fxml"),
    CHAT_LIST("/iwish/client/features/chat/presentation/ChatListView.fxml"),
    CHAT_ROOM("/iwish/client/features/chat/presentation/ChatRoomView.fxml"),
    NOTIFICATIONS("/iwish/client/features/notification/presentation/NotificationsView.fxml"),
    HOME("/iwish/client/features/friends/presentation/HomeView.fxml"),
    FRIENDS("/iwish/client/features/friends/presentation/FriendsView.fxml"),
    ADD_FRIEND("/iwish/client/features/friends/presentation/AddFriendView.fxml"),
    FRIEND_REQUESTS("/iwish/client/features/friends/presentation/FriendRequestsView.fxml"),
    WISHLIST("/iwish/client/features/wishlist/presentation/WishlistView.fxml"),
    CATALOG("/iwish/client/features/wishlist/presentation/CatalogView.fxml"),
    FRIEND_WISHLIST("/iwish/client/features/wishlist/presentation/FriendWishlistView.fxml"),
    SEND_VIDEO("/iwish/client/features/video/presentation/SendVideoView.fxml"),
    VIDEO_PLAYER("/iwish/client/features/video/presentation/VideoPlayerView.fxml"),
    CONTRIBUTE("/iwish/client/features/contribution/presentation/ContributeView.fxml");

    private final String fxmlPath;

    Screen(String fxmlPath) {
        this.fxmlPath = fxmlPath;
    }

    public String getFxmlPath() {
        return fxmlPath;
    }
}
