package iwish.server;

import iwish.server.core.net.ServerCore;
import iwish.server.core.ui.ServerDashboardController;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class ServerApp extends Application {

    private ServerCore core;

    @Override
    public void start(Stage stage) throws Exception {
        ServerConfig config = ServerConfig.parse(getParameters().getRaw());
        core = new ServerCore(config.port(), config.dbDir());

        FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/iwish/server/core/ui/ServerDashboardView.fxml"));
        loader.setController(new ServerDashboardController(core));
        stage.setTitle("i-Wish Server");
        stage.setScene(new Scene(loader.load()));
        stage.show();
    }

    @Override
    public void stop() {
        if (core != null) {
            core.stop();
        }
    }
}
