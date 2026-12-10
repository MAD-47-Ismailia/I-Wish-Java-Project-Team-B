package iwish.server.core.net;

import iwish.server.ServerConfig;
import java.io.IOException;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;


public final class ServerCore {

    private final ServerConfig config;
    private final RequestDispatcher dispatcher;
    private final SessionRegistry sessionRegistry;

    private final Set<ClientHandler> activeClients = ConcurrentHashMap.newKeySet();
    private final AtomicLong connectionSequence = new AtomicLong(1);

    private volatile Consumer<String> logListener = msg -> {};
    private volatile Runnable statusListener = () -> {};

    private ServerSocket serverSocket;
    private ExecutorService clientExecutor;
    private Thread acceptThread;
    private volatile boolean running;

    public ServerCore(ServerConfig config, RequestDispatcher dispatcher, SessionRegistry sessionRegistry) {
        this.config = Objects.requireNonNull(config, "config");
        this.dispatcher = Objects.requireNonNull(dispatcher, "dispatcher");
        this.sessionRegistry = Objects.requireNonNull(sessionRegistry, "sessionRegistry");
    }

   
    public synchronized void start() throws IOException {
        if (running) {
            return;
        }
        ServerSocket socket = new ServerSocket(config.getPort());
        ExecutorService executor = Executors.newCachedThreadPool(runnable -> {
            Thread thread = new Thread(runnable, "iwish-client-" + connectionSequence.get());
            thread.setDaemon(true);
            return thread;
        });

        this.serverSocket = socket;
        this.clientExecutor = executor;
        this.running = true;

        this.acceptThread = new Thread(() -> acceptLoop(socket, executor), "iwish-accept");
        this.acceptThread.setDaemon(true);
        this.acceptThread.start();

        log("[INFO] Server started on " + resolveLanIp() + ":" + socket.getLocalPort());
        notifyStatus();
    }

    public synchronized void stop() {
        if (!running && serverSocket == null) {
            return;
        }
        running = false;
        ServerSocket socket = this.serverSocket;
        this.serverSocket = null;
        if (socket != null) {
            try {
                socket.close();
            } catch (IOException ignored) {
                // Best-effort close.
            }
        }

        for (ClientHandler client : new ArrayList<>(activeClients)) {
            client.close();
        }
        activeClients.clear();
        sessionRegistry.clear();

        if (clientExecutor != null) {
            clientExecutor.shutdownNow();
            clientExecutor = null;
        }
        if (acceptThread != null) {
            try {
                acceptThread.join(1000);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            }
            acceptThread = null;
        }

        log("[INFO] Server stopped");
        notifyStatus();
    }

    public boolean isRunning() {
        return running;
    }

    public int getPort() {
        ServerSocket socket = this.serverSocket;
        return socket != null ? socket.getLocalPort() : config.getPort();
    }

    public List<ClientHandler> getConnectedClients() {
        return new ArrayList<>(activeClients);
    }

    public int getConnectedClientCount() {
        return activeClients.size();
    }

    public void setLogListener(Consumer<String> logListener) {
        this.logListener = logListener != null ? logListener : msg -> {};
    }

    public void setStatusListener(Runnable statusListener) {
        this.statusListener = statusListener != null ? statusListener : () -> {};
    }


    public static String resolveLanIp() {
        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            while (interfaces != null && interfaces.hasMoreElements()) {
                NetworkInterface netIf = interfaces.nextElement();
                if (!netIf.isUp() || netIf.isLoopback() || netIf.isVirtual()) {
                    continue;
                }
                Enumeration<InetAddress> addresses = netIf.getInetAddresses();
                while (addresses.hasMoreElements()) {
                    InetAddress addr = addresses.nextElement();
                    if (addr instanceof Inet4Address && !addr.isLoopbackAddress() && addr.isSiteLocalAddress()) {
                        return addr.getHostAddress();
                    }
                }
            }
            return InetAddress.getLocalHost().getHostAddress();
        } catch (IOException ex) {
            return "127.0.0.1";
        }
    }

    private void acceptLoop(ServerSocket socket, ExecutorService executor) {
        while (running && !socket.isClosed()) {
            try {
                Socket clientSocket = socket.accept();
                long id = connectionSequence.getAndIncrement();
                ClientHandler handler = new ClientHandler(
                        id,
                        clientSocket,
                        dispatcher,
                        sessionRegistry,
                        this::onClientDisconnected,
                        this::log,
                        this::notifyStatus
                );
                activeClients.add(handler);
                log("[INFO] Client #" + id + " connected from " + handler.getRemoteAddress());
                notifyStatus();
                executor.execute(handler);
            } catch (IOException ex) {
                if (running) {
                    log("[ERR] Accept error: " + ex.getMessage());
                }
            }
        }
    }

    private void onClientDisconnected(ClientHandler handler) {
        if (activeClients.remove(handler)) {
            log("[INFO] Client #" + handler.getConnectionId() + " removed");
            notifyStatus();
        }
    }

    private void log(String message) {
        logListener.accept(message);
    }

    private void notifyStatus() {
        statusListener.run();
    }
}
