package iwish.server;

import javafx.application.Application;


public final class ServerLauncher {

    private ServerLauncher() {
    }

    public static void main(String[] args) {
        Application.launch(ServerApp.class, args);
    }
}
