package iwish.server.core;
import iwish.server.features.auth.application.AdminSeeder;
import iwish.server.features.auth.application.ServerAdminAuthService;
import java.util.Optional;
import iwish.common.protocol.MessageType;
import iwish.common.protocol.Response;
import iwish.server.ServerConfig;
import iwish.server.core.db.Database;
import iwish.server.core.db.TransactionConnection;
import iwish.server.core.db.TransactionRunner;
import iwish.server.core.net.RequestDispatcher;
import iwish.server.core.net.ServerCore;
import iwish.server.core.net.SessionRegistry;
import iwish.server.features.auth.application.AuthService;
import iwish.server.features.auth.application.PasswordHasher;
import iwish.server.features.auth.data.UserRepository;
import iwish.server.features.auth.handler.GetProfileHandler;
import iwish.server.features.auth.handler.LoginHandler;
import iwish.server.features.auth.handler.LogoutHandler;
import iwish.server.features.auth.handler.RegisterHandler;
import iwish.server.features.auth.handler.UpdateProfileHandler;
import iwish.server.features.chat.ChatModule;
import iwish.server.features.contribution.ContributionModule;
import iwish.server.features.contribution.api.RefundApi;
import iwish.server.features.contribution.api.ContributionApi;
import iwish.server.features.contribution.application.ContributionApiImpl;
import iwish.server.features.video.data.VideoFileCleaner;
import iwish.server.features.contribution.data.JdbcContributionRepository;
import iwish.server.features.friends.FriendsModule;
import iwish.server.features.friends.api.FriendsApi;
import iwish.server.features.friends.application.FriendsApiImpl;
import iwish.server.features.friends.data.JdbcFriendshipRepository;
import iwish.server.features.notification.NotificationModule;
import iwish.server.features.video.VideoModule;
import iwish.server.features.wishlist.WishlistModule;
import iwish.server.features.wishlist.api.WishlistApi;
import iwish.server.features.wishlist.application.ManageCatalogUseCase;
import iwish.server.features.wishlist.data.JdbcCatalogRepository;
import iwish.server.features.wishlist.domain.CatalogRepository;
import java.util.Objects;


public final class AppContext {

    private final ServerConfig config;
    private final Database database;
    private final TransactionRunner transactionRunner;
    private final SessionRegistry sessionRegistry;
    private final PasswordHasher passwordHasher;
    private final UserRepository userRepository;
    private final AuthService authService;
    private final TransactionConnection connections;
    private final FriendsApi friendsApi;
    private final CatalogRepository catalogRepository;
    private final ManageCatalogUseCase manageCatalogUseCase;
    private final WishlistModule wishlistModule;
    private final WishlistApi wishlistApi;
    private final ContributionApi contributionApi;
    private final RefundApi refundApi;
    private final NotificationModule notificationModule;
    private final ChatModule chatModule;
    private final VideoModule videoModule;
    private final FriendsModule friendsModule;
    private final ContributionModule contributionModule;
    private final RequestDispatcher requestDispatcher;
    private final ServerCore serverCore;
    private final ServerAdminAuthService adminAuthService;
    private volatile String adminEmail = "";

    public AppContext() {
        this(new ServerConfig());
    }

    public AppContext(ServerConfig config) {
        this.config = Objects.requireNonNull(config, "config");
        this.database = new Database(config.getDatabasePath());
        this.transactionRunner = new TransactionRunner(database);
        this.sessionRegistry = new SessionRegistry();
        this.passwordHasher = new PasswordHasher();
        this.userRepository = new UserRepository(transactionRunner);
        this.authService = new AuthService(userRepository, passwordHasher, transactionRunner);
        this.connections = new TransactionConnection(transactionRunner);
        this.friendsApi = new FriendsApiImpl(new JdbcFriendshipRepository(connections));
        this.catalogRepository = new JdbcCatalogRepository(connections);
        this.manageCatalogUseCase = new ManageCatalogUseCase(transactionRunner, catalogRepository);
        this.notificationModule = new NotificationModule(transactionRunner, sessionRegistry);
        this.refundApi = ContributionModule.refundApi(
                transactionRunner, notificationModule.getApi(), new VideoFileCleaner(config.getUploadsDirectory()));
        this.wishlistModule = new WishlistModule(transactionRunner, friendsApi, refundApi);
        this.wishlistApi = wishlistModule.getApi();
        this.chatModule = new ChatModule(transactionRunner, sessionRegistry, friendsApi, wishlistApi);
        this.contributionApi = new ContributionApiImpl(new JdbcContributionRepository(connections));
        this.videoModule = new VideoModule(
                transactionRunner,
                wishlistApi,
                contributionApi,
                notificationModule.getApi(),
                config.getUploadsDirectory());
        this.friendsModule = new FriendsModule(transactionRunner, sessionRegistry, notificationModule.getApi(), refundApi);
        this.contributionModule = new ContributionModule(transactionRunner, friendsApi, notificationModule.getApi());
        this.requestDispatcher = new RequestDispatcher();
        this.serverCore = new ServerCore(config, requestDispatcher, sessionRegistry);
                this.adminAuthService = createAdminAuthService();
        
        registerHandlers();
    }

   
    private void registerHandlers() {
       
        requestDispatcher.register(MessageType.SYSTEM_PING,
                (request, session) -> Response.ok(MessageType.SYSTEM_PING, request.getRequestId()));

        
        requestDispatcher.register(MessageType.AUTH_REGISTER, new RegisterHandler(authService));
        requestDispatcher.register(MessageType.AUTH_LOGIN, new LoginHandler(authService, sessionRegistry));
        requestDispatcher.register(MessageType.AUTH_LOGOUT, new LogoutHandler(authService, sessionRegistry));
        requestDispatcher.register(MessageType.AUTH_PROFILE_GET, new GetProfileHandler(authService));
        requestDispatcher.register(MessageType.AUTH_PROFILE_UPDATE, new UpdateProfileHandler(authService));

        notificationModule.register(requestDispatcher);
        chatModule.register(requestDispatcher);
        wishlistModule.register(requestDispatcher);
        friendsModule.register(requestDispatcher);
        contributionModule.register(requestDispatcher);
        videoModule.register(requestDispatcher);

      
    }
    private ServerAdminAuthService createAdminAuthService() {
        return new ServerAdminAuthService(
                email -> email.equals(adminEmail)
                        ? userRepository.findByEmail(email)
                                .map(u -> new ServerAdminAuthService.AdminAccount(u.passwordHash(), u.role()))
                        : Optional.empty(),
                passwordHasher::verify);
    }

    public void seedAdmin() {
        ServerConfig.AdminCredentials creds = config.loadAdminCredentials();
        new AdminSeeder(userRepository, passwordHasher)
                .ensureAdmin(creds.fullName(), creds.email(), creds.password());
        this.adminEmail = creds.email();
    }

    public ServerAdminAuthService getAdminAuthService() {
        return adminAuthService;
    }
   
    public void initialize() {
        config.ensureDirectories();
        database.initialize();
    }

    
    public void shutdown() {
        videoModule.shutdown();
        serverCore.stop();
        database.shutdown();
    }

    public ServerConfig getConfig() {
        return config;
    }

    public Database getDatabase() {
        return database;
    }

    public TransactionRunner getTransactionRunner() {
        return transactionRunner;
    }

    public SessionRegistry getSessionRegistry() {
        return sessionRegistry;
    }

    public AuthService getAuthService() {
        return authService;
    }

    public ManageCatalogUseCase getManageCatalogUseCase() {
        return manageCatalogUseCase;
    }

    public RequestDispatcher getRequestDispatcher() {
        return requestDispatcher;
    }

    public ServerCore getServerCore() {
        return serverCore;
    }
}
