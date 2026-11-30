package iwish.server.core.net;

import java.io.IOException;
import java.io.OutputStream;
import java.net.Socket;
import java.util.function.Consumer;

/** Serves one connected client on its own thread. */
public class ClientHandler implements Runnable {

    private final Socket socket;
    private final Consumer<ClientHandler> onClosed;

    public ClientHandler(Socket socket, Consumer<ClientHandler> onClosed) {
        this.socket = socket;
        this.onClosed = onClosed;
    }

    @Override
    public void run() {
        try {
            // TODO milestone 1: read messages and dispatch them once PROTOCOL.md (Q2) is agreed.
            socket.getInputStream().transferTo(OutputStream.nullOutputStream());
        } catch (IOException e) {
            // Client disconnected, or the server is stopping.
        } finally {
            close();
            onClosed.accept(this);
        }
    }

    public void close() {
        try {
            socket.close();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
