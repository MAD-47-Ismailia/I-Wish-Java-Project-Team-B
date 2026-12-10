package iwish.server;

import iwish.server.core.AppContext;
import iwish.server.core.ui.ServerDashboardController;
import java.io.IOException;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

public final class ServerApp extends Application {

    private static final String DASHBOARD_FXML = "/iwish/server/core/ui/ServerDashboardView.fxml";

    private AppContext appContext;

    @Override
    public void init() {
        appContext = new AppContext();
        appContext.initialize();
    }

    @Override
    public void start(Stage stage) throws IOException {
        FXMLLoader loader = new FXMLLoader(ServerApp.class.getResource(DASHBOARD_FXML));
        Parent root = loader.load();
        ServerDashboardController controller = loader.getController();
        controller.bind(appContext);

        Scene scene = new Scene(root);
        stage.setTitle("i-Wish Local Server & Admin Utility");
        stage.setMinWidth(880);
        stage.setMinHeight(620);
        stage.setScene(scene);
        stage.show();
    }

    @Override
    public void stop() {
        if (appContext != null) {
            appContext.shutdown();
        }
    }
}
