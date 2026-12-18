package iwish.client.core.network;

import iwish.client.core.event.EventBus;
import iwish.common.protocol.Event;
import iwish.common.protocol.Message;
import iwish.common.protocol.MessageType;
import iwish.common.protocol.Request;
import iwish.common.protocol.Response;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.ObjectInputFilter;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class ServerConnection implements ServerTransport, AutoCloseable {

    private static final Logger LOGGER = Logger.getLogger(ServerConnection.class.getName());

    private final ClientConfig config;
    private final ResponseRouter responseRouter;
    private final EventBus eventBus;
    private final Object writeLock = new Object();

    private Socket socket;
    private DataInputStream dataIn;
    private DataOutputStream dataOut;
    private Thread readerThread;
    private volatile boolean connected;
    private volatile Runnable onConnectionLost;
    private ScheduledExecutorService heartbeat;
    private int missedPings;

    /** How often an idle connection is checked; two missed pings in a row count as a lost connection. */
    static final long HEARTBEAT_MS = 10_000;

    public ServerConnection(ClientConfig config, ResponseRouter responseRouter, EventBus eventBus) {
        this.config = Objects.requireNonNull(config, "config");
        this.responseRouter = Objects.requireNonNull(responseRouter, "responseRouter");
        this.eventBus = Objects.requireNonNull(eventBus, "eventBus");
    }

    @Override
    public synchronized void connect() {
        if (isConnected()) {
            return;
        }
        closeQuietly();
        try {
            Socket newSocket = new Socket();
            newSocket.connect(
                    new InetSocketAddress(config.getHost(), config.getPort()),
                    ClientConfig.CONNECT_TIMEOUT_MS);
            this.socket = newSocket;
            this.dataOut = new DataOutputStream(newSocket.getOutputStream());
            this.dataIn = new DataInputStream(newSocket.getInputStream());
            this.connected = true;

            Thread reader = new Thread(() -> readLoop(newSocket, dataIn), "iwish-client-reader");
            reader.setDaemon(true);
            this.readerThread = reader;
            reader.start();
            startHeartbeat();
        } catch (IOException ex) {
            LOGGER.log(Level.WARNING,
                    "Failed to connect to " + config.getHost() + ":" + config.getPort(), ex);
            closeQuietly();
            throw new ServiceException(UserMessages.GENERIC, ex);
        }
    }

    @Override
    public Response send(Request request) {
        Objects.requireNonNull(request, "request");
        if (request.getRequestId() == null || request.getRequestId().isBlank()) {
            throw new IllegalArgumentException("Request must carry a non-blank requestId");
        }
        if (!isConnected()) {
            connect();
        }

        CompletableFuture<Response> pending = responseRouter.register(request.getRequestId());
        try {
            synchronized (writeLock) {
                if (!connected || dataOut == null) {
                    throw new IOException("Socket not open");
                }
                writeFrame(dataOut, request);
            }
            return pending.get(ClientConfig.REQUEST_TIMEOUT_MS, TimeUnit.MILLISECONDS);
        } catch (TimeoutException ex) {
            responseRouter.remove(request.getRequestId());
            LOGGER.log(Level.WARNING, "Timed out waiting for response to " + request.getType(), ex);
            throw new ServiceException(UserMessages.GENERIC, ex);
        } catch (InterruptedException ex) {
            responseRouter.remove(request.getRequestId());
            Thread.currentThread().interrupt();
            LOGGER.log(Level.WARNING, "Interrupted waiting for response to " + request.getType(), ex);
            throw new ServiceException(UserMessages.GENERIC, ex);
        } catch (ExecutionException ex) {
            responseRouter.remove(request.getRequestId());
            Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
            LOGGER.log(Level.WARNING, "Request failed for " + request.getType(), cause);
            throw new ServiceException(UserMessages.GENERIC, cause);
        } catch (IOException ex) {
            responseRouter.remove(request.getRequestId());
            LOGGER.log(Level.WARNING, "I/O failure sending " + request.getType(), ex);
            close();
            notifyConnectionLost();
            throw new ServiceException(UserMessages.GENERIC, ex);
        }
    }

    @Override
    public synchronized void close() {
        connected = false;
        closeQuietly();
        responseRouter.failAll(new IOException("Connection closed"));
    }

    @Override
    public boolean isConnected() {
        Socket s = this.socket;
        return connected && s != null && s.isConnected() && !s.isClosed();
    }

    public static void writeFrame(DataOutputStream out, Message message) throws IOException {
        Objects.requireNonNull(out, "out");
        Objects.requireNonNull(message, "message");
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (ObjectOutputStream oos = new ObjectOutputStream(baos)) {
            oos.writeObject(message);
            oos.flush();
        }
        byte[] bytes = baos.toByteArray();
        if (bytes.length < 1 || bytes.length > ClientConfig.MAX_FRAME_BYTES) {
            throw new IOException("Frame size out of bounds: " + bytes.length);
        }
        out.writeInt(bytes.length);
        out.write(bytes);
        out.flush();
    }

    public static Object readFrame(DataInputStream in) throws IOException, ClassNotFoundException {
        Objects.requireNonNull(in, "in");
        int length = in.readInt();
        if (length < 1 || length > ClientConfig.MAX_FRAME_BYTES) {
            throw new IOException("Invalid frame length: " + length);
        }
        byte[] bytes = new byte[length];
        in.readFully(bytes);
        try (ObjectInputStream ois = new ObjectInputStream(new ByteArrayInputStream(bytes))) {
            ois.setObjectInputFilter(ObjectInputFilter.Config.createFilter(ClientConfig.OBJECT_INPUT_FILTER));
            return ois.readObject();
        }
    }

    private void readLoop(Socket activeSocket, DataInputStream in) {
        try {
            while (connected && !activeSocket.isClosed()) {
                Object obj = readFrame(in);
                if (obj instanceof Response response) {
                    responseRouter.complete(response);
                } else if (obj instanceof Event event) {
                    eventBus.publish(event);
                }
            }
        } catch (EOFException ignored) {
        } catch (IOException | ClassNotFoundException ex) {
            LOGGER.log(Level.WARNING, "Reader loop terminated: " + ex.getMessage(), ex);
        }   finally {
            boolean lost = false;
            synchronized (this) {
                if (this.socket == activeSocket) {
                    connected = false;
                    closeQuietly();
                    responseRouter.failAll(new IOException("Connection closed"));
                    lost = true;
                }
            }
            if (lost) {
                notifyConnectionLost();
            }
        }
    }

    /**
     * A pulled cable or a sleeping laptop never closes the socket, so the reader would wait forever.
     * Pinging the server notices that within ~20 seconds and treats it like any other lost connection.
     */
    private synchronized void startHeartbeat() {
        if (heartbeat != null) {
            return;
        }
        heartbeat = Executors.newSingleThreadScheduledExecutor(task -> {
            Thread thread = new Thread(task, "iwish-client-heartbeat");
            thread.setDaemon(true);
            return thread;
        });
        heartbeat.scheduleWithFixedDelay(this::ping, HEARTBEAT_MS, HEARTBEAT_MS, TimeUnit.MILLISECONDS);
    }

    private void ping() {
        Socket pinged = this.socket;
        if (!isConnected()) {
            missedPings = 0;
            return;
        }
        try {
            send(Request.of(MessageType.SYSTEM_PING));
            missedPings = 0;
        } catch (RuntimeException ex) {
            if (++missedPings < 2) {
                return;
            }
            missedPings = 0;
            boolean lost = false;
            synchronized (this) {
                if (this.socket == pinged && pinged != null) {
                    connected = false;
                    closeQuietly();
                    responseRouter.failAll(new IOException("Server stopped answering"));
                    lost = true;
                }
            }
            if (lost) {
                notifyConnectionLost();
            }
        }
    }

    private void closeQuietly() {
        Socket s = this.socket;
        this.socket = null;
        this.dataIn = null;
        this.dataOut = null;
        if (s != null) {
            try {
                s.close();
            } catch (IOException ignored) {
            }
        }
    }
    public void setOnConnectionLost(Runnable listener) {
        this.onConnectionLost = listener;
    }

    private void notifyConnectionLost() {
        Runnable listener = onConnectionLost;
        if (listener == null) {
            return;
        }
        try {
            listener.run();
        } catch (RuntimeException ex) {
            LOGGER.log(Level.WARNING, "Connection-lost listener failed", ex);
        }
    }
}
