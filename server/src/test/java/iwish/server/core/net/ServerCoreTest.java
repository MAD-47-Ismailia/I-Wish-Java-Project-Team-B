package iwish.server.core.net;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.net.ConnectException;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ServerCoreTest {

    @TempDir Path dir;

    @Test
    void start_afterStop_acceptsClientsAgain() throws Exception {
        ServerCore core = new ServerCore(0, dir.resolve("db").toString());
        for (int round = 0; round < 2; round++) {
            core.start();
            int port = core.getPort();
            try (Socket client = new Socket("127.0.0.1", port)) {
                client.setSoTimeout(5000);
                core.stop();
                assertDisconnected(client);
            }
            assertThrows(ConnectException.class, () -> new Socket("127.0.0.1", port));
        }
    }

    @Test
    void start_portInUse_throwsAndStaysStopped() throws Exception {
        try (ServerSocket taken = new ServerSocket(0)) {
            ServerCore core = new ServerCore(taken.getLocalPort(), dir.resolve("db").toString());
            assertThrows(IOException.class, core::start);
            assertFalse(core.isRunning());
        }
    }

    /** The server may close with FIN (read returns -1) or RST (SocketException). */
    private static void assertDisconnected(Socket client) throws IOException {
        try {
            assertEquals(-1, client.getInputStream().read());
        } catch (SocketException reset) {
            // also disconnected
        }
    }
}
