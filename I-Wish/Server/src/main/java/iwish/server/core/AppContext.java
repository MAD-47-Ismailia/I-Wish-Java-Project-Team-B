package iwish.server.core;

import iwish.common.protocol.MessageType;
import iwish.common.protocol.Response;
import iwish.server.ServerConfig;
import iwish.server.core.db.Database;
import iwish.server.core.db.TransactionRunner;
import iwish.server.core.net.RequestDispatcher;
import iwish.server.core.net.ServerCore;
import iwish.server.core.net.SessionRegistry;
import iwish.server.features.auth.application.AuthService;
import iwish.server.features.auth.application.PasswordHasher;
import iwish.server.features.auth.data.UserRepository;
import iwish.server.features.auth.handler.LoginHandler;
import iwish.server.features.auth.handler.LogoutHandler;
import iwish.server.features.auth.handler.RegisterHandler;
import java.util.Objects;


public final class AppContext {

    private final ServerConfig config;
    private final Database database;
    private final TransactionRunner transactionRunner;
    private final SessionRegistry sessionRegistry;
    private final PasswordHasher passwordHasher;
    private final UserRepository userRepository;
    private final AuthService authService;
    private final RequestDispatcher requestDispatcher;
    private final ServerCore serverCore;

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
        this.authService = new AuthService(userRepository, passwordHasher);
        this.requestDispatcher = new RequestDispatcher();
        this.serverCore = new ServerCore(config, requestDispatcher, sessionRegistry);
        registerHandlers();
    }

   
    private void registerHandlers() {
       
        requestDispatcher.register(MessageType.SYSTEM_PING,
                (request, session) -> Response.ok(MessageType.SYSTEM_PING, request.getRequestId()));

        
        requestDispatcher.register(MessageType.AUTH_REGISTER, new RegisterHandler(authService));
        requestDispatcher.register(MessageType.AUTH_LOGIN, new LoginHandler(authService, sessionRegistry));
        requestDispatcher.register(MessageType.AUTH_LOGOUT, new LogoutHandler(authService, sessionRegistry));

      
    }

   
    public void initialize() {
        config.ensureDirectories();
        database.initialize();
    }

    
    public void shutdown() {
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

    public RequestDispatcher getRequestDispatcher() {
        return requestDispatcher;
    }

    public ServerCore getServerCore() {
        return serverCore;
    }
}
