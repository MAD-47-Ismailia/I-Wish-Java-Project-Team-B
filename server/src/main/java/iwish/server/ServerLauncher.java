package iwish.server;

import iwish.server.core.net.ServerCore;
import java.util.List;
import javafx.application.Application;

/**
 * Server JAR entry point.
 *   java -jar iwish-server.jar                  -> opens the server admin GUI
 *   java -jar iwish-server.jar --headless ...   -> no GUI (used by CI)
 */
public class ServerLauncher {

    public static void main(String[] args) throws Exception {
        ServerConfig config = ServerConfig.parse(List.of(args));

        if (config.headless()) {
            ServerCore core = new ServerCore(config.port(), config.dbDir());
            core.start();
            Runtime.getRuntime().addShutdownHook(new Thread(core::stop));
            Thread.currentThread().join(); // keep running until killed
        } else {
            Application.launch(ServerApp.class, args);
        }
    }
}
