package iwish.client;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class ClientApp extends Application {

    @Override
    public void start(Stage stage) throws Exception {
        Parent root = FXMLLoader.load(getClass().getResource("/iwish/client/features/auth/presentation/LoginView.fxml"));
        stage.setTitle("i-Wish");
        stage.setScene(new Scene(root));
        stage.show();

        if (Boolean.getBoolean("iwish.smoke")) {
            SmokeCheck.run();
        }
    }
}
