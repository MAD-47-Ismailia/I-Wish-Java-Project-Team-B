package iwish.server.core.net;

import iwish.server.core.db.Database;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Opens Derby and the server socket, and runs one thread per client. */
public class ServerCore {

    private final int port;
    private final Database database;
    private final Set<ClientHandler> clients = ConcurrentHashMap.newKeySet();
    private volatile ServerSocket serverSocket;

    public ServerCore(int port, String dbDir) {
        this.port = port;
        this.database = new Database(dbDir);
    }

    public synchronized void start() throws IOException {
        if (isRunning()) {
            return;
        }
        database.open();
        try {
            serverSocket = new ServerSocket(port);
        } catch (IOException e) {
            database.close();
            throw new IOException("Cannot listen on port " + port + ": " + e.getMessage(), e);
        }
        startDaemon(() -> acceptClients(serverSocket), "accept-loop");
    }

    public synchronized void stop() {
        if (!isRunning()) {
            return;
        }
        ServerSocket socket = serverSocket;
        serverSocket = null;
        try {
            socket.close(); // makes accept() throw, which ends the accept loop
        } catch (IOException e) {
            e.printStackTrace();
        }
        clients.forEach(ClientHandler::close);
        database.close();
    }

    public boolean isRunning() {
        return serverSocket != null;
    }

    public int getPort() {
        ServerSocket socket = serverSocket;
        return socket == null ? port : socket.getLocalPort();
    }

    private void acceptClients(ServerSocket listening) {
        while (!listening.isClosed()) {
            try {
                Socket socket = listening.accept();
                ClientHandler handler = new ClientHandler(socket, clients::remove);
                clients.add(handler);
                if (listening.isClosed()) {
                    handler.close(); // stop() ran while we were accepting
                }
                startDaemon(handler, "client-" + socket.getRemoteSocketAddress());
            } catch (IOException e) {
                if (!listening.isClosed()) {
                    e.printStackTrace();
                }
            }
        }
    }

    private static void startDaemon(Runnable work, String name) {
        Thread thread = new Thread(work, name);
        thread.setDaemon(true);
        thread.start();
    }
}
