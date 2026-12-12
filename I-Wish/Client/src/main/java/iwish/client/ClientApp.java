package iwish.client;

import iwish.client.core.AppContext;
import iwish.client.core.navigation.Navigator;
import iwish.client.core.navigation.Screen;
import iwish.client.core.presentation.Motion;
import javafx.application.Application;
import javafx.stage.Stage;

public final class ClientApp extends Application {

    private AppContext appContext;
    private Navigator navigator;

    @Override
    public void init() {
        String[] rawArgs = getParameters() != null
                ? getParameters().getRaw().toArray(String[]::new)
                : new String[0];
        appContext = new AppContext(rawArgs);
        Motion.setEnabled(appContext.getConfig().isAnimationsEnabled());
    }

    @Override
    public void start(Stage stage) {
        navigator = new Navigator(stage, appContext);
        stage.setTitle("i-Wish");
        navigator.show(Screen.LOGIN);
        stage.show();
    }

    @Override
    public void stop() {
        if (navigator != null) {
            navigator.shutdown();
        }
        if (appContext != null) {
            appContext.shutdown();
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
