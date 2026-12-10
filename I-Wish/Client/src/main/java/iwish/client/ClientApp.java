package iwish.client;

import iwish.client.core.navigation.Navigator;
import iwish.client.core.navigation.Screen;
import javafx.application.Application;
import javafx.stage.Stage;

/**
 * JavaFX application entry point for the i-Wish desktop client.
 */
public final class ClientApp extends Application {

    @Override
    public void start(Stage stage) {
        Navigator navigator = new Navigator(stage);
        stage.setTitle("i-Wish");
        navigator.show(Screen.LOGIN);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
