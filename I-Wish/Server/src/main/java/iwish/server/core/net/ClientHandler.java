package iwish.server.core.net;

import iwish.common.protocol.ErrorCode;
import iwish.common.protocol.Message;
import iwish.common.protocol.Request;
import iwish.common.protocol.Response;
import iwish.server.ServerConfig;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.ObjectInputFilter;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.time.Instant;
import java.util.Objects;
import java.util.function.Consumer;


public final class ClientHandler implements Runnable {

    private final long connectionId;
    private final Socket socket;
    private final RequestDispatcher dispatcher;
    private final SessionRegistry sessionRegistry;
    private final Consumer<ClientHandler> onDisconnect;
    private final Consumer<String> logger;
    private final Runnable onSessionChanged;

    private final Object writeLock = new Object();
    private final Instant connectedAt = Instant.now();

    private DataInputStream dataIn;
    private DataOutputStream dataOut;
    private volatile Integer userId;
    private volatile String userDisplay = "Guest";
    private volatile boolean closed;

   
    public ClientHandler(long connectionId,
                         Socket socket,
                         RequestDispatcher dispatcher,
                         SessionRegistry sessionRegistry,
                         Consumer<ClientHandler> onDisconnect,
                         Consumer<String> logger,
                         Runnable onSessionChanged) {
        this.connectionId = connectionId;
        this.socket = Objects.requireNonNull(socket, "socket");
        this.dispatcher = Objects.requireNonNull(dispatcher, "dispatcher");
        this.sessionRegistry = Objects.requireNonNull(sessionRegistry, "sessionRegistry");
        this.onDisconnect = Objects.requireNonNull(onDisconnect, "onDisconnect");
        this.logger = Objects.requireNonNull(logger, "logger");
        this.onSessionChanged = Objects.requireNonNull(onSessionChanged, "onSessionChanged");
    }

    @Override
    public void run() {
        try {
            this.dataIn = new DataInputStream(socket.getInputStream());
            this.dataOut = new DataOutputStream(socket.getOutputStream());

            while (!closed && !socket.isClosed()) {
                int length = dataIn.readInt();
                if (length < 1 || length > ServerConfig.MAX_FRAME_BYTES) {
                    logger.accept("[WARN] Rejecting invalid frame length " + length
                            + " from " + getRemoteAddress());
                    break;
                }

                byte[] payload = new byte[length];
                dataIn.readFully(payload);

                Object decoded;
                try {
                    decoded = deserializeFrame(payload);
                } catch (ClassNotFoundException | IOException ex) {
                    logger.accept("[WARN] Rejected deserialization from " + getRemoteAddress()
                            + ": " + ex.getMessage());
                    sendQuietly(Response.error(null, null, ErrorCode.VALIDATION_FAILED, "Invalid frame payload"));
                    continue;
                }

                if (!(decoded instanceof Request request)) {
                    sendQuietly(Response.error(null, null, ErrorCode.VALIDATION_FAILED, "Expected Request"));
                    continue;
                }

                Response response = dispatcher.dispatch(request, this);
                sendMessage(response);
            }
        } catch (EOFException ignored) {
            // Normal client disconnect.
        } catch (IOException ex) {
            if (!closed) {
                logger.accept("[INFO] Client #" + connectionId + " disconnected: " + ex.getMessage());
            }
        } finally {
            closeInternal(true);
        }
    }

   
    public void sendMessage(Message message) throws IOException {
        Objects.requireNonNull(message, "message");
        byte[] bytes = serializeFrame(message);
        synchronized (writeLock) {
            if (closed || dataOut == null) {
                throw new IOException("Client connection is closed");
            }
            dataOut.writeInt(bytes.length);
            dataOut.write(bytes);
            dataOut.flush();
        }
    }

    public boolean sendQuietly(Message message) {
        try {
            sendMessage(message);
            return true;
        } catch (IOException ex) {
            return false;
        }
    }

  
    public void setAuthenticatedUser(int userId, String displayLabel) {
        this.userId = userId;
        this.userDisplay = displayLabel != null && !displayLabel.isBlank() ? displayLabel : ("User #" + userId);
        onSessionChanged.run();
    }

  
    public void clearAuthenticatedUser() {
        this.userId = null;
        this.userDisplay = "Guest";
        onSessionChanged.run();
    }

    public Integer getUserId() {
        return userId;
    }

    public boolean isAuthenticated() {
        return userId != null;
    }

    public long getConnectionId() {
        return connectionId;
    }

    public String getUserDisplay() {
        return userDisplay;
    }

    public String getRemoteAddress() {
        if (socket.getRemoteSocketAddress() == null) {
            return "unknown";
        }
        return socket.getRemoteSocketAddress().toString();
    }

    public Instant getConnectedAt() {
        return connectedAt;
    }

    public void closeFromRegistry() {
        this.userId = null;
        this.userDisplay = "Replaced";
        closeInternal(false);
    }

    public void close() {
        closeInternal(true);
    }

    private void closeInternal(boolean removeFromRegistry) {
        if (closed) {
            return;
        }
        closed = true;
        Integer uid = this.userId;
        if (removeFromRegistry && uid != null) {
            sessionRegistry.remove(uid, this);
        }
        try {
            socket.close();
        } catch (IOException ignored) {
            // Best-effort close.
        } finally {
            onDisconnect.accept(this);
        }
    }

    private static Object deserializeFrame(byte[] payload) throws IOException, ClassNotFoundException {
        try (ObjectInputStream ois = new ObjectInputStream(new ByteArrayInputStream(payload))) {
            ois.setObjectInputFilter(ObjectInputFilter.Config.createFilter(ServerConfig.OBJECT_INPUT_FILTER));
            return ois.readObject();
        }
    }

    private static byte[] serializeFrame(Message message) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (ObjectOutputStream oos = new ObjectOutputStream(baos)) {
            oos.writeObject(message);
            oos.flush();
        }
        return baos.toByteArray();
    }
}
