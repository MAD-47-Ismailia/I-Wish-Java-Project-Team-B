package iwish.client.core;

import iwish.client.core.event.EventBus;
import iwish.client.core.network.ClientConfig;
import iwish.client.core.network.ResponseRouter;
import iwish.client.core.network.ServerConnection;
import iwish.client.features.auth.application.AuthService;
import iwish.client.features.contribution.application.ContributionService;
import iwish.client.features.friends.application.FriendsService;
import java.util.Objects;

public final class AppContext {

    private final ClientConfig config;
    private final ResponseRouter responseRouter;
    private final EventBus eventBus;
    private final ServerConnection serverConnection;
    private final SessionHolder sessionHolder;
    private final AuthService authService;
    private final FriendsService friendsService;
    private final ContributionService contributionService;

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
        this.friendsService = new FriendsService();
        this.contributionService = new ContributionService();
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
}
