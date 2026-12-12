package iwish.client.core.navigation;

import iwish.client.features.auth.presentation.LoginController;
import iwish.client.features.auth.presentation.RegisterController;
import iwish.client.features.contribution.application.ContributionService;
import iwish.client.features.contribution.presentation.ContributeController;
import iwish.client.features.friends.application.FriendsService;
import iwish.client.features.friends.presentation.AddFriendController;
import iwish.client.features.friends.presentation.FriendRequestsController;
import iwish.client.features.friends.presentation.FriendsController;
import iwish.client.features.friends.presentation.HomeController;
import java.io.IOException;
import java.net.URL;
import java.util.Objects;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * Loads FXML screens, injects {@link Navigator} into controllers, and applies the shared stylesheet.
 */
public final class Navigator {

    private static final String THEME_CSS = "/iwish/client/styles/theme.css";
    private static final double MIN_WIDTH = 900.0;
    private static final double MIN_HEIGHT = 700.0;

    private final Stage stage;
    private final FriendsService friendsService = new FriendsService();
    private final ContributionService contributionService = new ContributionService();
    private Scene scene;

    public Navigator(Stage stage) {
        this.stage = Objects.requireNonNull(stage, "stage");
    }

    /**
     * Loads and displays the given {@link Screen} on the primary stage.
     */
    public void show(Screen screen) {
        Objects.requireNonNull(screen, "screen");
        URL fxmlUrl = Navigator.class.getResource(screen.getFxmlPath());
        if (fxmlUrl == null) {
            throw new IllegalStateException("FXML resource not found on classpath: " + screen.getFxmlPath());
        }
        URL cssUrl = Navigator.class.getResource(THEME_CSS);
        if (cssUrl == null) {
            throw new IllegalStateException("CSS resource not found on classpath: " + THEME_CSS);
        }

        FXMLLoader loader = new FXMLLoader(fxmlUrl);
        loader.setControllerFactory(this::createController);

        Parent root;
        try {
            root = loader.load();
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to load FXML screen: " + screen.getFxmlPath(), ex);
        }

        String cssExternal = cssUrl.toExternalForm();
        boolean rootAlreadyHasTheme = root.getStylesheets().contains(cssExternal);

        if (scene == null) {
            scene = new Scene(root);
            if (!rootAlreadyHasTheme) {
                scene.getStylesheets().add(cssExternal);
            }
            stage.setScene(scene);
            double prefWidth = root.prefWidth(-1);
            double prefHeight = root.prefHeight(-1);
            stage.setMinWidth(MIN_WIDTH);
            stage.setMinHeight(MIN_HEIGHT);
            stage.setWidth(prefWidth > 0 ? Math.max(prefWidth, MIN_WIDTH) : MIN_WIDTH);
            stage.setHeight(prefHeight > 0 ? Math.max(prefHeight, MIN_HEIGHT) : MIN_HEIGHT);
            stage.setResizable(true);
        } else {
            scene.setRoot(root);
            if (!rootAlreadyHasTheme && !scene.getStylesheets().contains(cssExternal)) {
                scene.getStylesheets().add(cssExternal);
            }
        }
    }

    private Object createController(Class<?> controllerClass) {
        if (controllerClass == LoginController.class) {
            return new LoginController(this);
        }
        if (controllerClass == RegisterController.class) {
            return new RegisterController(this);
        }
        if (controllerClass == HomeController.class) {
            return new HomeController(this, friendsService);
        }
        if (controllerClass == FriendsController.class) {
            return new FriendsController(this, friendsService);
        }
        if (controllerClass == AddFriendController.class) {
            return new AddFriendController(this, friendsService);
        }
        if (controllerClass == FriendRequestsController.class) {
            return new FriendRequestsController(this, friendsService);
        }
        if (controllerClass == ContributeController.class) {
            return new ContributeController(this, contributionService);
        }
        try {
            return controllerClass.getDeclaredConstructor().newInstance();
        } catch (Exception ex) {
            throw new IllegalStateException("Cannot instantiate controller: " + controllerClass.getName(), ex);
        }
    }
}
