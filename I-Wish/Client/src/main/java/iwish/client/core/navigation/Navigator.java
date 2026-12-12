package iwish.client.core.navigation;

import iwish.client.core.AppContext;
import iwish.client.core.network.ClientConfig;
import iwish.client.core.presentation.Motion;
import iwish.client.core.presentation.background.AnimatedBackground;
import iwish.client.features.auth.presentation.LoginController;
import iwish.client.features.auth.presentation.RegisterController;
import iwish.client.features.contribution.presentation.ContributeController;
import iwish.client.features.friends.presentation.AddFriendController;
import iwish.client.features.friends.presentation.FriendRequestsController;
import iwish.client.features.friends.presentation.FriendsController;
import iwish.client.features.friends.presentation.HomeController;
import iwish.common.protocol.MessageType;
import java.io.IOException;
import java.net.URL;
import java.util.Objects;
import java.util.Optional;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

public final class Navigator {

    private static final String THEME_CSS = "/iwish/client/styles/theme.css";
    private static final double MIN_WIDTH = 900.0;
    private static final double MIN_HEIGHT = 640.0;

    private final Stage stage;
    private final AppContext appContext;
    private final AnimatedBackground animatedBackground = new AnimatedBackground();
    private final StackPane contentHost = new StackPane();
    private final Pane confettiOverlay = new Pane();
    private final StackPane shellRoot = new StackPane();

    private Scene scene;
    private Object activeController;
    private Runnable giftCompletedUnsub;
    private Runnable itemBoughtUnsub;

    public Navigator(Stage stage, AppContext appContext) {
        this.stage = Objects.requireNonNull(stage, "stage");
        this.appContext = Objects.requireNonNull(appContext, "appContext");

        confettiOverlay.setMouseTransparent(true);
        confettiOverlay.setPickOnBounds(false);

        shellRoot.getChildren().addAll(animatedBackground, contentHost, confettiOverlay);
        applyThemeClasses();
        subscribeToCelebrationEvents();
    }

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

        if (activeController instanceof ScreenLifecycle lifecycle) {
            lifecycle.onLeave();
        }

        FXMLLoader loader = new FXMLLoader(fxmlUrl);
        loader.setControllerFactory(this::createController);

        Parent viewRoot;
        try {
            viewRoot = loader.load();
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to load FXML screen: " + screen.getFxmlPath(), ex);
        }
        activeController = loader.getController();

        String cssExternal = cssUrl.toExternalForm();
        applyBackgroundIntensity(screen);

        if (scene == null) {
            contentHost.getChildren().setAll(viewRoot);
            scene = new Scene(shellRoot);
            if (!viewRoot.getStylesheets().contains(cssExternal)) {
                scene.getStylesheets().add(cssExternal);
            }
            stage.setScene(scene);
            double prefWidth = viewRoot.prefWidth(-1);
            double prefHeight = viewRoot.prefHeight(-1);
            stage.setMinWidth(MIN_WIDTH);
            stage.setMinHeight(MIN_HEIGHT);
            stage.setWidth(prefWidth > 0 ? Math.max(prefWidth, 1024.0) : 1024.0);
            stage.setHeight(prefHeight > 0 ? Math.max(prefHeight, 680.0) : 680.0);
            stage.setResizable(true);
        } else {
            contentHost.getChildren().setAll(viewRoot);
            if (!viewRoot.getStylesheets().contains(cssExternal)
                    && !scene.getStylesheets().contains(cssExternal)) {
                scene.getStylesheets().add(cssExternal);
            }
            Motion.playScreenTransition(viewRoot);
        }
    }

    public void playConfetti() {
        Motion.confettiBurst(confettiOverlay);
    }

    public void setDarkTheme(boolean darkTheme) {
        appContext.getConfig().setDarkTheme(darkTheme);
        applyThemeClasses();
    }

    public boolean showServerAddressDialog() {
        ClientConfig config = appContext.getConfig();
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.initOwner(stage);
        dialog.setTitle("Server Address");
        dialog.setHeaderText("Change server host and port");

        ButtonType saveButton = new ButtonType("Save", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveButton, ButtonType.CANCEL);

        TextField hostField = new TextField(config.getHost());
        TextField portField = new TextField(Integer.toString(config.getPort()));
        Label validationLabel = new Label();
        validationLabel.setStyle("-fx-text-fill: #B42335;");

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(16));
        grid.add(new Label("Host:"), 0, 0);
        grid.add(hostField, 1, 0);
        grid.add(new Label("Port:"), 0, 1);
        grid.add(portField, 1, 1);
        grid.add(validationLabel, 0, 2, 2, 1);

        dialog.getDialogPane().setContent(grid);

        Optional<ButtonType> result = dialog.showAndWait();
        if (result.isPresent() && result.get() == saveButton) {
            try {
                int parsedPort = Integer.parseInt(portField.getText().trim());
                config.updateServerAddress(hostField.getText(), parsedPort);
                appContext.getServerConnection().close();
                return true;
            } catch (IllegalArgumentException ex) {
                return false;
            }
        }
        return false;
    }

    public void shutdown() {
        if (activeController instanceof ScreenLifecycle lifecycle) {
            lifecycle.onLeave();
        }
        animatedBackground.stop();
        if (giftCompletedUnsub != null) {
            giftCompletedUnsub.run();
        }
        if (itemBoughtUnsub != null) {
            itemBoughtUnsub.run();
        }
    }

    private void applyBackgroundIntensity(Screen screen) {
        if (!appContext.getConfig().isAnimationsEnabled()) {
            animatedBackground.setIntensity(AnimatedBackground.Intensity.OFF);
            shellRoot.getStyleClass().remove("has-animated-bg");
            return;
        }
        AnimatedBackground.Intensity intensity = switch (screen) {
            case REGISTER -> AnimatedBackground.Intensity.FULL;
            case CHAT_ROOM -> AnimatedBackground.Intensity.OFF;
            default -> AnimatedBackground.Intensity.LIGHT;
        };
        animatedBackground.setIntensity(intensity);
        if (intensity == AnimatedBackground.Intensity.OFF) {
            shellRoot.getStyleClass().remove("has-animated-bg");
        } else if (!shellRoot.getStyleClass().contains("has-animated-bg")) {
            shellRoot.getStyleClass().add("has-animated-bg");
        }
    }

    private void applyThemeClasses() {
        boolean dark = appContext.getConfig().isDarkTheme();
        animatedBackground.setDarkTheme(dark);
        if (dark) {
            if (!shellRoot.getStyleClass().contains("theme-dark")) {
                shellRoot.getStyleClass().add("theme-dark");
            }
        } else {
            shellRoot.getStyleClass().remove("theme-dark");
        }
    }

    private void subscribeToCelebrationEvents() {
        giftCompletedUnsub = appContext.getEventBus().subscribe(
                MessageType.EVENT_GIFT_COMPLETED,
                event -> Platform.runLater(this::playConfetti));
        itemBoughtUnsub = appContext.getEventBus().subscribe(
                MessageType.EVENT_ITEM_BOUGHT,
                event -> Platform.runLater(this::playConfetti));
    }

    private Object createController(Class<?> controllerClass) {
        if (controllerClass == LoginController.class) {
            return new LoginController(this, appContext.getAuthService());
        }
        if (controllerClass == RegisterController.class) {
            return new RegisterController(this, appContext.getAuthService());
        }
        if (controllerClass == HomeController.class) {
            return new HomeController(this, appContext.getFriendsService());
        }
        if (controllerClass == FriendsController.class) {
            return new FriendsController(this, appContext.getFriendsService());
        }
        if (controllerClass == AddFriendController.class) {
            return new AddFriendController(this, appContext.getFriendsService());
        }
        if (controllerClass == FriendRequestsController.class) {
            return new FriendRequestsController(this, appContext.getFriendsService());
        }
        if (controllerClass == ContributeController.class) {
            return new ContributeController(this, appContext.getContributionService());
        }
        try {
            return controllerClass.getDeclaredConstructor().newInstance();
        } catch (Exception ex) {
            throw new IllegalStateException("Cannot instantiate controller: " + controllerClass.getName(), ex);
        }
    }
}
