package iwish.server;

import iwish.server.core.AppContext;
import iwish.server.core.SingleInstanceLock;
import iwish.server.core.ui.ServerDashboardController;
import iwish.server.core.ui.ServerLoginController;
import java.io.IOException;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.stage.Stage;

public final class ServerApp extends Application {

    private static final String LOGIN_FXML = "/iwish/server/core/ui/ServerLoginView.fxml";
    private static final String DASHBOARD_FXML = "/iwish/server/core/ui/ServerDashboardView.fxml";
    private static final String THEME_CSS = "/iwish/server/styles/theme.css";

    private SingleInstanceLock instanceLock;
    private AppContext appContext;
    private String startupError;

    @Override
    public void init() {
        instanceLock = SingleInstanceLock.tryAcquire().orElse(null);
        if (instanceLock == null) {
            return;
        }
        try {
            appContext = new AppContext();
            appContext.initialize();
            appContext.seedAdmin();
        } catch (RuntimeException ex) {
            startupError = ex.getMessage() != null ? ex.getMessage() : ex.toString();
        }
    }

    @Override
    public void start(Stage stage) throws IOException {
        if (instanceLock == null) {
            showFatal("The server is already running on this device.",
                    "Close the other i-Wish server window first.");
            return;
        }
        if (startupError != null) {
            showFatal("The server could not start.", startupError);
            return;
        }
        showLogin(stage);
    }

    private void showLogin(Stage stage) throws IOException {
        FXMLLoader loader = new FXMLLoader(ServerApp.class.getResource(LOGIN_FXML));
        Parent root = loader.load();
        ServerLoginController controller = loader.getController();
        controller.init(appContext.getAdminAuthService(), () -> showDashboard(stage));

        Scene scene = new Scene(root, 520, 560);
        scene.getStylesheets().add(ServerApp.class.getResource(THEME_CSS).toExternalForm());
        stage.setTitle("i-Wish Server - Admin Login");
        stage.setScene(scene);
        stage.show();
    }

    private void showDashboard(Stage stage) {
        try {
            FXMLLoader loader = new FXMLLoader(ServerApp.class.getResource(DASHBOARD_FXML));
            Parent root = loader.load();
            ServerDashboardController controller = loader.getController();
            controller.bind(appContext);

            stage.setTitle("i-Wish Local Server & Admin Utility");
            stage.setMinWidth(880);
            stage.setMinHeight(620);
            stage.setScene(new Scene(root));
            stage.sizeToScene();
            stage.centerOnScreen();
        } catch (IOException ex) {
            throw new IllegalStateException("Cannot open the server dashboard", ex);
        }
    }

    private void showFatal(String header, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR, message);
        alert.setTitle("i-Wish Server");
        alert.setHeaderText(header);
        alert.showAndWait();
        Platform.exit();
    }

    @Override
    public void stop() {
        try {
            if (appContext != null) {
                appContext.shutdown();
            }
        } finally {
            if (instanceLock != null) {
                instanceLock.close();
            }
        }
    }
}