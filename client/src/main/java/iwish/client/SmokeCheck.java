package iwish.client;

import java.net.InetSocketAddress;
import java.net.Socket;
import javafx.application.Platform;

/**
 * Used only by CI. Call SmokeCheck.run() at the end of ClientApp.start()
 * when -Diwish.smoke=true is set. It confirms the first screen loaded and
 * the server is reachable, then closes the app with exit code 0 or 1.
 */
public class SmokeCheck {

    public static void run() {
        Thread t = new Thread(() -> {
            int code = 0;
            try (Socket socket = new Socket()) {
                String server = System.getProperty("iwish.server");
                if (server == null) {
                    throw new IllegalStateException("Set -Diwish.server=<host>:<port>");
                }
                String[] hostPort = server.split(":");
                socket.connect(new InetSocketAddress(hostPort[0], Integer.parseInt(hostPort[1])), 5000);
                // Later: send a real PING request here and check for PONG,
                // once Protocol.md is agreed.
                System.out.println("SMOKE OK: UI loaded and server reachable");
            } catch (Exception e) {
                e.printStackTrace();
                code = 1;
            }
            final int exitCode = code;
            Platform.runLater(() -> {
                Platform.exit();
                System.exit(exitCode);
            });
        });
        t.setDaemon(true);
        t.start();
    }
}
