package iwish.client.core;

import iwish.client.core.event.EventBus;
import iwish.client.core.network.ClientConfig;
import iwish.client.core.network.ResponseRouter;
import iwish.client.core.network.ServerConnection;
import iwish.client.features.auth.application.AuthService;
import iwish.client.features.contribution.application.ContributionService;
import iwish.client.features.friends.application.FriendsService;
import java.util.Objects;
import iwish.client.features.chat.application.ChatService;
import iwish.client.features.notification.application.NotificationService;
import iwish.client.features.video.application.VideoService;
import iwish.client.features.wishlist.application.WishlistService;

public final class AppContext {

    private final ClientConfig config;
    private final ResponseRouter responseRouter;
    private final EventBus eventBus;
    private final ServerConnection serverConnection;
    private final SessionHolder sessionHolder;
    private final AuthService authService;
    private final FriendsService friendsService;
    private final ContributionService contributionService;
    private final ChatService chatService;
    private final NotificationService notificationService;
    private final WishlistService wishlistService;
    private final VideoService videoService;

    public AppContext(String[] args) {
        this(ClientConfig.load(args));
    }

    public AppContext(ClientConfig config) {
        this.config = Objects.requireNonNull(config, "config");
        this.responseRouter = new ResponseRouter();
        this.eventBus = new EventBus();
        this.serverConnection = new ServerConnection(config, responseRouter, eventBus);
        this.sessionHolder = new SessionHolder();
        this.authService = new AuthService(serverConnection, sessionHolder);
        this.friendsService = new FriendsService(serverConnection);
        this.contributionService = new ContributionService(serverConnection, friendsService);
        this.chatService = new ChatService(serverConnection, sessionHolder);
        this.notificationService = new NotificationService(serverConnection);
        this.wishlistService = new WishlistService(serverConnection);
        this.videoService = new VideoService(serverConnection);
    }

    public void shutdown() {
        serverConnection.close();
        sessionHolder.clear();
    }

    public ClientConfig getConfig() {
        return config;
    }

    public EventBus getEventBus() {
        return eventBus;
    }

    public ServerConnection getServerConnection() {
        return serverConnection;
    }

    public SessionHolder getSessionHolder() {
        return sessionHolder;
    }

    public AuthService getAuthService() {
        return authService;
    }

    public FriendsService getFriendsService() {
        return friendsService;
    }

    public ContributionService getContributionService() {
        return contributionService;
    }
    
        public ChatService getChatService() {
        return chatService;
    }

        public NotificationService getNotificationService() {
        return notificationService;
    }

    public WishlistService getWishlistService() {
        return wishlistService;
    }

    public VideoService getVideoService() {
        return videoService;
    }
}
