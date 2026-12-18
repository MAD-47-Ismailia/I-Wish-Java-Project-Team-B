package iwish.client.core.navigation;

import iwish.client.core.AppContext;
import iwish.client.core.network.ClientConfig;
import iwish.client.core.presentation.AvatarView;
import iwish.client.core.presentation.BrandMark;
import iwish.client.core.presentation.FeedbackAlerts;
import iwish.client.core.presentation.Motion;
import iwish.client.core.presentation.ResponsiveLayout;
import iwish.client.core.presentation.background.AnimatedBackground;
import iwish.client.features.auth.presentation.LoginController;
import iwish.client.features.auth.presentation.RegisterController;
import iwish.client.features.auth.presentation.SessionNoticeController;
import iwish.client.features.chat.presentation.ChatListController;
import iwish.client.features.chat.presentation.ChatRoomController;
import iwish.client.features.contribution.presentation.ContributeController;
import iwish.client.features.friends.application.Friend;
import iwish.client.features.friends.presentation.AddFriendController;
import iwish.client.features.friends.presentation.FriendRequestsController;
import iwish.client.features.friends.presentation.FriendsController;
import iwish.client.features.friends.presentation.HomeController;
import iwish.client.features.notification.presentation.NotificationsController;
import iwish.common.notification.Notification;
import iwish.client.features.profile.presentation.ProfileController;
import iwish.client.features.video.presentation.SendVideoController;
import iwish.client.features.video.presentation.VideoPlayerController;
import iwish.client.features.wishlist.presentation.CatalogController;
import iwish.client.features.wishlist.presentation.FriendWishlistController;
import iwish.client.features.wishlist.presentation.WishlistController;
import iwish.common.auth.User;
import iwish.common.chat.ChatRoomType;
import iwish.common.protocol.MessageType;
import java.io.IOException;
import java.net.URL;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.animation.FadeTransition;
import javafx.animation.PauseTransition;
import javafx.animation.SequentialTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.Duration;

public final class Navigator {

    @FunctionalInterface
    interface NavigationRenderer {
        Object render(Screen screen, Object args, boolean animateTransition);
    }

    private static final String THEME_CSS = "/iwish/client/styles/theme.css";

    private final NavigationHistory history = new NavigationHistory();
    private final Stage stage;
    private final AppContext appContext;
    private final NavigationRenderer customRenderer;

    private AnimatedBackground animatedBackground;
    private BorderPane appShell;
    private VBox sidebarPane;
    private StackPane contentHost;
    private Pane confettiOverlay;
    private StackPane shellRoot;

    private final Map<Screen, Button> navButtons = new EnumMap<>(Screen.class);
    private final Map<Screen, Label> navLabels = new EnumMap<>(Screen.class);
    private Label brandLabel;
    private Button collapseButton;
    private Button themeButton;
    private Label themeLabel;
    private HBox profileChip;
    private AvatarView sidebarAvatarView;
    private VBox sidebarProfileText;
    private Label sidebarUserNameLabel;
    private Label sidebarUserEmailLabel;
    private Button logoutButton;
    private Label logoutLabel;

    private boolean sidebarCollapsed;
    private Boolean manualCollapseOverride;
    private Scene scene;
    private Object activeController;
    private Runnable giftCompletedUnsub;
    private Runnable itemBoughtUnsub;
    private Runnable sessionReplacedUnsub;
    private Runnable sessionHolderUnsub;
    private Runnable notificationToastUnsub;

    public Navigator(Stage stage, AppContext appContext) {
        this.stage = Objects.requireNonNull(stage, "stage");
        this.appContext = Objects.requireNonNull(appContext, "appContext");
        this.customRenderer = null;

        this.animatedBackground = new AnimatedBackground();
        this.appShell = new BorderPane();
        this.contentHost = new StackPane();
        this.confettiOverlay = new Pane();
        this.shellRoot = new StackPane();

        animatedBackground.prefWidthProperty().bind(shellRoot.widthProperty());
        animatedBackground.prefHeightProperty().bind(shellRoot.heightProperty());
        confettiOverlay.setMouseTransparent(true);
        confettiOverlay.setPickOnBounds(false);

        this.sidebarPane = buildSidebar();
        appShell.setCenter(contentHost);
        shellRoot.getChildren().addAll(animatedBackground, appShell, confettiOverlay);

        applyThemeClasses();
        subscribeToEvents();
    }

    Navigator(NavigationRenderer customRenderer) {
        this.stage = null;
        this.appContext = null;
        this.customRenderer = Objects.requireNonNull(customRenderer, "customRenderer");
    }

    public void show(Screen screen) {
        navigateTo(screen, null);
    }

    public <T> void navigateTo(Screen screen, T args) {
        Objects.requireNonNull(screen, "screen");

        Screen effectiveScreen = screen;
        Object effectiveArgs = args;
        if (effectiveScreen == Screen.CHAT_ROOM && !(effectiveArgs instanceof ChatRoomArgs)) {
            effectiveScreen = Screen.CHAT_LIST;
            effectiveArgs = null;
        }
        if (effectiveScreen == Screen.FRIEND_WISHLIST && !(effectiveArgs instanceof Friend)) {
            effectiveScreen = Screen.FRIENDS;
            effectiveArgs = null;
        }
        if ((effectiveScreen == Screen.SEND_VIDEO || effectiveScreen == Screen.VIDEO_PLAYER)
                && !(effectiveArgs instanceof VideoScreenArgs)) {
            effectiveScreen = Screen.NOTIFICATIONS;
            effectiveArgs = null;
        }

        if (isResetBoundary(effectiveScreen)) {
            history.resetTo(effectiveScreen, effectiveArgs);
        } else {
            Optional<NavigationHistory.Entry> previous = history.getCurrent();
            if (previous.isPresent() && isResetBoundary(previous.get().screen())) {
                history.resetTo(effectiveScreen, effectiveArgs);
            } else {
                history.navigateTo(effectiveScreen, effectiveArgs);
            }
        }

        renderScreen(effectiveScreen, effectiveArgs, scene != null || customRenderer != null);
    }

    public boolean back() {
        Optional<NavigationHistory.Entry> previous = history.back();
        if (previous.isEmpty()) {
            return false;
        }
        NavigationHistory.Entry entry = previous.get();
        renderScreen(entry.screen(), entry.args(), true);
        return true;
    }

    public boolean canGoBack() {
        return history.canGoBack();
    }

    public void clearHistory() {
        history.clear();
    }

    public Optional<Screen> getCurrentScreen() {
        return history.getCurrent().map(NavigationHistory.Entry::screen);
    }

    public Optional<Object> getCurrentArgs() {
        return history.getCurrent().map(NavigationHistory.Entry::args);
    }

    public User updateProfile(byte[] avatarBytes, LocalDate birthDate) {
        return updateProfile(avatarBytes, false, birthDate);
    }

    public User updateProfile(byte[] avatarBytes, boolean removeAvatar, LocalDate birthDate) {
        if (appContext == null) {
            throw new IllegalStateException("AppContext is unavailable.");
        }
        User updated = appContext.getAuthService().updateProfile(avatarBytes, removeAvatar, birthDate);
        if (Platform.isFxApplicationThread()) {
            refreshSidebarProfile();
        } else {
            Platform.runLater(this::refreshSidebarProfile);
        }
        return updated;
    }

    public void playConfetti() {
        if (confettiOverlay != null) {
            Motion.confettiBurst(confettiOverlay);
        }
    }

    public void setDarkTheme(boolean darkTheme) {
        if (appContext == null) {
            return;
        }
        appContext.getConfig().setDarkTheme(darkTheme);
        applyThemeClasses();
        updateThemeButtonText();
    }

    public void cycleTheme() {
        if (appContext == null) {
            return;
        }
        ClientConfig.ThemePreference current = appContext.getConfig().getThemePreference();
        ClientConfig.ThemePreference next = switch (current) {
            case LIGHT -> ClientConfig.ThemePreference.DARK;
            case DARK -> ClientConfig.ThemePreference.SYSTEM;
            case SYSTEM -> ClientConfig.ThemePreference.LIGHT;
        };
        appContext.getConfig().setThemePreference(next);
        applyThemeClasses();
        updateThemeButtonText();
    }

    public boolean showServerAddressDialog() {
        if (stage == null || appContext == null) {
            return false;
        }
        ClientConfig config = appContext.getConfig();
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.initOwner(stage);
        dialog.setTitle("Server Address");
        dialog.setHeaderText("Change server host and port");
        if (scene != null && !scene.getStylesheets().isEmpty()) {
            dialog.getDialogPane().getStylesheets().addAll(scene.getStylesheets());
        }
        if (config.isDarkTheme()) {
            dialog.getDialogPane().getStyleClass().add("theme-dark");
        }

        ButtonType saveButton = new ButtonType("Save", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveButton, ButtonType.CANCEL);

        TextField hostField = new TextField(config.getHost());
        TextField portField = new TextField(Integer.toString(config.getPort()));
        Label validationLabel = new Label();
        validationLabel.getStyleClass().add("field-hint-error");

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

    public void performLogout() {
        if (customRenderer != null || appContext == null) {
            clearHistory();
            if (customRenderer != null) {
                show(Screen.LOGIN);
            }
            return;
        }
        if (logoutButton != null) {
            logoutButton.setDisable(true);
        }
        BackgroundTask.run("client-logout",
                () -> {
                    try {
                        appContext.getAuthService().logout();
                    } catch (RuntimeException ignored) {
                    }
                    return null;
                },
                done -> finishLogoutUi(),
                failure -> finishLogoutUi());
    }

    private void finishLogoutUi() {
        if (logoutButton != null) {
            logoutButton.setDisable(false);
        }
        clearHistory();
        show(Screen.LOGIN);
    }

    public void shutdown() {
        if (activeController instanceof ScreenLifecycle lifecycle) {
            lifecycle.onLeave();
        }
        if (animatedBackground != null) {
            animatedBackground.stop();
        }
        if (giftCompletedUnsub != null) {
            giftCompletedUnsub.run();
        }
        if (itemBoughtUnsub != null) {
            itemBoughtUnsub.run();
        }
        if (sessionReplacedUnsub != null) {
            sessionReplacedUnsub.run();
        }
        if (sessionHolderUnsub != null) {
            sessionHolderUnsub.run();
        }
        if (notificationToastUnsub != null) {
            notificationToastUnsub.run();
        }
        if (appContext != null) {
            appContext.getServerConnection().setOnConnectionLost(null);
        }
    }

    @SuppressWarnings("unchecked")
    static <T> void deliverNavigationArgs(Object controller, T args) {
        if (controller instanceof NavigationAware<?> aware) {
            ((NavigationAware<T>) aware).onNavigated(args);
        }
    }

    private void renderScreen(Screen screen, Object args, boolean animateTransition) {
        if (customRenderer != null) {
            if (activeController instanceof ScreenLifecycle lifecycle) {
                lifecycle.onLeave();
            }
            Object controller = customRenderer.render(screen, args, animateTransition);
            deliverNavigationArgs(controller, args);
            activeController = controller;
            return;
        }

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

        FeedbackAlerts.attach(loader.getNamespace(), viewRoot);
        Object loadedController = loader.getController();
        Object effectiveArgs = args;
        if (effectiveArgs == null && (screen == Screen.SESSION_REPLACED || screen == Screen.CONNECTION_LOST)) {
            effectiveArgs = screen;
        }
        deliverNavigationArgs(loadedController, effectiveArgs);

        activeController = loadedController;

        String cssExternal = cssUrl.toExternalForm();
        applyBackgroundIntensity(screen, effectiveArgs);
        if (screen == Screen.NOTIFICATIONS) {
            shellRoot.getChildren().removeIf(node -> node.getStyleClass().contains("live-toast"));
        }
        updateSidebarVisibilityAndActiveState(screen);

        if (scene == null) {
            contentHost.getChildren().setAll(viewRoot);
            scene = new Scene(shellRoot);
            if (!viewRoot.getStylesheets().contains(cssExternal)) {
                scene.getStylesheets().add(cssExternal);
            }
            ResponsiveLayout.bindToScene(shellRoot);
            stage.setScene(scene);

            Rectangle2D visualBounds = javafx.stage.Screen.getPrimary().getVisualBounds();
            ResponsiveLayout.WindowBounds initialBounds = ResponsiveLayout.computeInitialWindowBounds(
                    visualBounds.getMinX(),
                    visualBounds.getMinY(),
                    visualBounds.getWidth(),
                    visualBounds.getHeight());
            stage.setMinWidth(Math.min(ResponsiveLayout.MIN_WINDOW_WIDTH, visualBounds.getWidth()));
            stage.setMinHeight(Math.min(ResponsiveLayout.MIN_WINDOW_HEIGHT, visualBounds.getHeight()));
            stage.setWidth(initialBounds.width());
            stage.setHeight(initialBounds.height());
            stage.setX(initialBounds.x());
            stage.setY(initialBounds.y());
            stage.setResizable(true);

            scene.widthProperty().addListener((obs, o, newWidth) -> onSceneWidthChanged(newWidth.doubleValue()));
            onSceneWidthChanged(initialBounds.width());
        } else {
            contentHost.getChildren().setAll(viewRoot);
            if (!viewRoot.getStylesheets().contains(cssExternal)
                    && !scene.getStylesheets().contains(cssExternal)) {
                scene.getStylesheets().add(cssExternal);
            }
            if (animateTransition) {
                Motion.playScreenTransition(viewRoot);
            }
        }
    }

    private void onSceneWidthChanged(double width) {
        if (manualCollapseOverride != null) {
            setSidebarCollapsed(manualCollapseOverride, false);
        } else {
            setSidebarCollapsed(ResponsiveLayout.shouldCollapseSidebar(width), true);
        }
    }

    private VBox buildSidebar() {
        VBox sidebar = new VBox(8.0);
        sidebar.getStyleClass().add("app-sidebar");
        sidebar.setPrefWidth(ResponsiveLayout.SIDEBAR_EXPANDED_WIDTH);
        sidebar.setMinWidth(ResponsiveLayout.SIDEBAR_COLLAPSED_WIDTH);
        sidebar.setMaxWidth(ResponsiveLayout.SIDEBAR_EXPANDED_WIDTH);

        brandLabel = new Label("i-Wish");
        brandLabel.getStyleClass().add("sidebar-brand-title");

        BrandMark brandMark = new BrandMark(18.0);

        Region headerSpacer = new Region();
        HBox.setHgrow(headerSpacer, Priority.ALWAYS);

        Region collapseIcon = new Region();
        collapseIcon.getStyleClass().addAll("sidebar-icon", "icon-menu");
        collapseButton = new Button();
        collapseButton.setGraphic(collapseIcon);
        collapseButton.getStyleClass().add("sidebar-collapse-btn");
        collapseButton.setTooltip(new Tooltip("Toggle sidebar"));
        collapseButton.setOnAction(event -> {
            boolean target = !sidebarCollapsed;
            manualCollapseOverride = target;
            setSidebarCollapsed(target, true);
        });

        HBox brandRow = new HBox(10.0, brandMark, brandLabel, headerSpacer, collapseButton);
        brandRow.setAlignment(Pos.CENTER_LEFT);
        brandRow.getStyleClass().add("sidebar-brand-row");

        VBox navGroup = new VBox(4.0);
        navGroup.getChildren().addAll(
                createNavItem(Screen.HOME, "Home", "icon-home"),
                createNavItem(Screen.WISHLIST, "My Wishes", "icon-gift"),
                createNavItem(Screen.CATALOG, "Catalog", "icon-catalog"),
                createNavItem(Screen.FRIENDS, "Friends", "icon-friends"),
                createNavItem(Screen.CHAT_LIST, "Chats", "icon-chat"),
                createNavItem(Screen.NOTIFICATIONS, "Notifications", "icon-bell"),
                createNavItem(Screen.CONTRIBUTE, "Contribute", "icon-contribute"),
                createNavItem(Screen.PROFILE, "Profile", "icon-profile"));

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        Region themeIcon = new Region();
        themeIcon.getStyleClass().addAll("sidebar-icon", "icon-theme");
        themeLabel = new Label();
        themeLabel.getStyleClass().add("sidebar-nav-label");
        themeButton = new Button();
        themeButton.setGraphic(new HBox(10.0, themeIcon, themeLabel));
        ((HBox) themeButton.getGraphic()).setAlignment(Pos.CENTER_LEFT);
        themeButton.setMaxWidth(Double.MAX_VALUE);
        themeButton.getStyleClass().add("sidebar-footer-btn");
        themeButton.setOnAction(event -> cycleTheme());
        updateThemeButtonText();

        sidebarAvatarView = new AvatarView(ResponsiveLayout.AVATAR_SMALL);
        sidebarAvatarView.setMouseTransparent(true);
        sidebarUserNameLabel = new Label("Guest");
        sidebarUserNameLabel.getStyleClass().add("sidebar-user-name");
        sidebarUserEmailLabel = new Label("");
        sidebarUserEmailLabel.getStyleClass().add("sidebar-user-email");
        sidebarProfileText = new VBox(2.0, sidebarUserNameLabel, sidebarUserEmailLabel);
        sidebarProfileText.setMinWidth(0);
        sidebarProfileText.setMouseTransparent(true);
        HBox.setHgrow(sidebarProfileText, Priority.ALWAYS);

        profileChip = new HBox(10.0, sidebarAvatarView, sidebarProfileText);
        profileChip.setAlignment(Pos.CENTER_LEFT);
        profileChip.getStyleClass().add("sidebar-profile-chip");
        profileChip.setPickOnBounds(true);
        profileChip.setOnMouseClicked(event -> navigateTo(Screen.PROFILE, null));
        Tooltip.install(profileChip, new Tooltip("Open My Profile"));

        Region logoutIcon = new Region();
        logoutIcon.getStyleClass().addAll("sidebar-icon", "icon-logout");
        logoutLabel = new Label("Sign out");
        logoutLabel.getStyleClass().add("sidebar-nav-label");
        HBox logoutContent = new HBox(10.0, logoutIcon, logoutLabel);
        logoutContent.setAlignment(Pos.CENTER_LEFT);
        logoutButton = new Button();
        logoutButton.setGraphic(logoutContent);
        logoutButton.setMaxWidth(Double.MAX_VALUE);
        logoutButton.getStyleClass().addAll("sidebar-footer-btn", "sidebar-logout-btn");
        logoutButton.setTooltip(new Tooltip("Sign out"));
        logoutButton.setOnAction(event -> performLogout());

        sidebar.getChildren().addAll(brandRow, navGroup, spacer, themeButton, profileChip, logoutButton);
        return sidebar;
    }

    private Button createNavItem(Screen targetScreen, String title, String iconStyleClass) {
        Region icon = new Region();
        icon.getStyleClass().addAll("sidebar-icon", iconStyleClass);
        Label label = new Label(title);
        label.getStyleClass().add("sidebar-nav-label");

        HBox content = new HBox(10.0, icon, label);
        content.setAlignment(Pos.CENTER_LEFT);

        Button button = new Button();
        button.setGraphic(content);
        button.setMaxWidth(Double.MAX_VALUE);
        button.getStyleClass().add("sidebar-nav-btn");
        button.setTooltip(new Tooltip(title));
        button.setOnAction(event -> navigateTo(targetScreen, null));

        navButtons.put(targetScreen, button);
        navLabels.put(targetScreen, label);
        return button;
    }

    private void setSidebarCollapsed(boolean collapsed, boolean animate) {
        if (sidebarPane == null) {
            return;
        }
        this.sidebarCollapsed = collapsed;
        double targetWidth = collapsed
                ? ResponsiveLayout.SIDEBAR_COLLAPSED_WIDTH
                : ResponsiveLayout.SIDEBAR_EXPANDED_WIDTH;

        if (collapsed) {
            if (!sidebarPane.getStyleClass().contains("app-sidebar-collapsed")) {
                sidebarPane.getStyleClass().add("app-sidebar-collapsed");
            }
        } else {
            sidebarPane.getStyleClass().remove("app-sidebar-collapsed");
        }

        boolean showText = !collapsed;
        setNodeVisible(brandLabel, showText);
        setNodeVisible(themeLabel, showText);
        setNodeVisible(logoutLabel, showText);
        setNodeVisible(sidebarProfileText, showText);
        for (Label navLabel : navLabels.values()) {
            setNodeVisible(navLabel, showText);
        }

        if (animate && Motion.isEnabled()) {
            Timeline timeline = new Timeline(
                    new KeyFrame(Duration.millis(200),
                            new KeyValue(sidebarPane.prefWidthProperty(), targetWidth),
                            new KeyValue(sidebarPane.maxWidthProperty(), targetWidth)));
            timeline.play();
        } else {
            sidebarPane.setPrefWidth(targetWidth);
            sidebarPane.setMaxWidth(targetWidth);
        }
    }

    private static void setNodeVisible(Node node, boolean visible) {
        if (node != null) {
            node.setVisible(visible);
            node.setManaged(visible);
        }
    }

    private void updateSidebarVisibilityAndActiveState(Screen screen) {
        if (appShell == null) {
            return;
        }
        boolean showSidebar = !isResetBoundary(screen);
        if (showSidebar) {
            if (appShell.getLeft() == null) {
                appShell.setLeft(sidebarPane);
            }
            refreshSidebarProfile();
            Screen highlighted = mapSidebarSection(screen);
            for (Map.Entry<Screen, Button> entry : navButtons.entrySet()) {
                Button btn = entry.getValue();
                if (entry.getKey() == highlighted) {
                    if (!btn.getStyleClass().contains("sidebar-nav-btn-active")) {
                        btn.getStyleClass().add("sidebar-nav-btn-active");
                    }
                } else {
                    btn.getStyleClass().remove("sidebar-nav-btn-active");
                }
            }
        } else {
            appShell.setLeft(null);
        }
    }

    private void refreshSidebarProfile() {
        if (appContext == null || sidebarAvatarView == null) {
            return;
        }
        Optional<User> current = appContext.getSessionHolder().getCurrentUser();
        if (current.isPresent()) {
            User user = current.get();
            sidebarUserNameLabel.setText(user.getFullName());
            sidebarUserEmailLabel.setText(user.getEmail());
            sidebarAvatarView.setAvatar(user.getAvatar(), user.getFullName());
        } else {
            sidebarUserNameLabel.setText("i-Wish Guest");
            sidebarUserEmailLabel.setText("");
            sidebarAvatarView.setAvatar(null, null);
        }
    }

    private void updateThemeButtonText() {
        if (themeLabel == null || appContext == null) {
            return;
        }
        ClientConfig.ThemePreference pref = appContext.getConfig().getThemePreference();
        String label = switch (pref) {
            case LIGHT -> "Theme: Light";
            case DARK -> "Theme: Dark";
            case SYSTEM -> "Theme: System";
        };
        themeLabel.setText(label);
        themeButton.setTooltip(new Tooltip(label));
    }

    private static Screen mapSidebarSection(Screen screen) {
        return switch (screen) {
            case ADD_FRIEND, FRIEND_REQUESTS, FRIEND_WISHLIST -> Screen.FRIENDS;
            case CHAT_ROOM -> Screen.CHAT_LIST;
            case SEND_VIDEO, VIDEO_PLAYER -> Screen.NOTIFICATIONS;
            default -> screen;
        };
    }

    private static boolean isResetBoundary(Screen screen) {
        return screen == Screen.LOGIN
                || screen == Screen.REGISTER
                || screen == Screen.SESSION_REPLACED
                || screen == Screen.CONNECTION_LOST;
    }

    private void applyBackgroundIntensity(Screen screen, Object args) {
        if (animatedBackground == null || appContext == null) {
            return;
        }
        if (!appContext.getConfig().isAnimationsEnabled()) {
            animatedBackground.setIntensity(AnimatedBackground.Intensity.OFF);
            shellRoot.getStyleClass().remove("has-animated-bg");
            return;
        }
        AnimatedBackground.Intensity intensity;
        if (screen == Screen.REGISTER || screen == Screen.PROFILE) {
            intensity = AnimatedBackground.Intensity.FULL;
        } else if (screen == Screen.CHAT_ROOM) {
            boolean secret = args instanceof ChatRoomArgs chatArgs && chatArgs.getRoomType() == ChatRoomType.GIFT_SECRET;
            intensity = secret ? AnimatedBackground.Intensity.OFF : AnimatedBackground.Intensity.LIGHT;
        } else {
            intensity = AnimatedBackground.Intensity.LIGHT;
        }
        animatedBackground.setIntensity(intensity);
        if (intensity == AnimatedBackground.Intensity.OFF) {
            shellRoot.getStyleClass().remove("has-animated-bg");
        } else if (!shellRoot.getStyleClass().contains("has-animated-bg")) {
            shellRoot.getStyleClass().add("has-animated-bg");
        }
    }

    private void applyThemeClasses() {
        if (appContext == null || shellRoot == null) {
            return;
        }
        boolean dark = appContext.getConfig().isDarkTheme();
        if (animatedBackground != null) {
            animatedBackground.setDarkTheme(dark);
        }
        if (dark) {
            if (!shellRoot.getStyleClass().contains("theme-dark")) {
                shellRoot.getStyleClass().add("theme-dark");
            }
        } else {
            shellRoot.getStyleClass().remove("theme-dark");
        }
    }

    private void subscribeToEvents() {
        giftCompletedUnsub = appContext.getEventBus().subscribe(
                MessageType.EVENT_GIFT_COMPLETED,
                event -> Platform.runLater(() -> {
                    if (appContext.getSessionHolder().isLoggedIn()) {
                        playConfetti();
                    }
                }));
        itemBoughtUnsub = appContext.getEventBus().subscribe(
                MessageType.EVENT_ITEM_BOUGHT,
                event -> Platform.runLater(() -> {
                    if (appContext.getSessionHolder().isLoggedIn()) {
                        playConfetti();
                    }
                }));
        appContext.getServerConnection().setOnConnectionLost(() -> Platform.runLater(() -> {
            if (appContext.getSessionHolder().isLoggedIn()) {
                appContext.getSessionHolder().clear();
                clearHistory();
                navigateTo(Screen.CONNECTION_LOST, Screen.CONNECTION_LOST);
            }
        }));
        sessionReplacedUnsub = appContext.getEventBus().subscribe(
                MessageType.EVENT_SESSION_REPLACED,
                event -> Platform.runLater(() -> {
                    if (appContext.getSessionHolder().isLoggedIn()) {
                        appContext.getSessionHolder().clear();
                        clearHistory();
                        navigateTo(Screen.SESSION_REPLACED, Screen.SESSION_REPLACED);
                    }
                }));
        sessionHolderUnsub = appContext.getSessionHolder().addListener(
                user -> Platform.runLater(this::refreshSidebarProfile));
        notificationToastUnsub = appContext.getEventBus().subscribe(
                MessageType.EVENT_NOTIFICATION_RECEIVED,
                event -> Platform.runLater(() -> {
                    if (appContext.getSessionHolder().isLoggedIn()
                            && !(activeController instanceof NotificationsController)
                            && event.getPayload() instanceof Notification notification) {
                        showNotificationToast(notification.getMessage());
                    }
                }));
    }

    /** A live notification while you're elsewhere in the app: a card in the corner that opens Notifications. */
    private void showNotificationToast(String message) {
        Label toast = new Label("🔔  " + message);
        toast.getStyleClass().add("live-toast");
        toast.setWrapText(true);
        toast.setMaxWidth(380);
        toast.setOnMouseClicked(click -> {
            shellRoot.getChildren().remove(toast);
            navigateTo(Screen.NOTIFICATIONS, null);
        });
        StackPane.setAlignment(toast, Pos.BOTTOM_RIGHT);
        StackPane.setMargin(toast, new Insets(0, 24, 24, 0));
        shellRoot.getChildren().removeIf(node -> node.getStyleClass().contains("live-toast"));
        shellRoot.getChildren().add(toast);
        FadeTransition in = new FadeTransition(Duration.millis(200), toast);
        in.setFromValue(0);
        in.setToValue(1);
        FadeTransition out = new FadeTransition(Duration.millis(400), toast);
        out.setToValue(0);
        out.setOnFinished(done -> shellRoot.getChildren().remove(toast));
        new SequentialTransition(in, new PauseTransition(Duration.seconds(6)), out).play();
    }

    private Object createController(Class<?> controllerClass) {
        if (controllerClass == LoginController.class) {
            return new LoginController(this, appContext.getAuthService());
        }
        if (controllerClass == RegisterController.class) {
            return new RegisterController(this, appContext.getAuthService());
        }
        if (controllerClass == SessionNoticeController.class) {
            return new SessionNoticeController(this);
        }
        if (controllerClass == ProfileController.class) {
            return new ProfileController(this, appContext.getAuthService(), appContext.getSessionHolder());
        }
        if (controllerClass == HomeController.class) {
            return new HomeController(this, appContext.getFriendsService(), appContext.getEventBus());
        }
        if (controllerClass == FriendsController.class) {
            return new FriendsController(this, appContext.getFriendsService(), appContext.getEventBus());
        }
        if (controllerClass == AddFriendController.class) {
            return new AddFriendController(this, appContext.getFriendsService());
        }
        if (controllerClass == FriendRequestsController.class) {
            return new FriendRequestsController(this, appContext.getFriendsService());
        }
        if (controllerClass == WishlistController.class) {
            return new WishlistController(this, appContext.getWishlistService());
        }
        if (controllerClass == CatalogController.class) {
            return new CatalogController(this, appContext.getWishlistService());
        }
        if (controllerClass == FriendWishlistController.class) {
            return new FriendWishlistController(this, appContext.getWishlistService(), appContext.getEventBus());
        }
        if (controllerClass == ChatListController.class) {
            return new ChatListController(this, appContext.getFriendsService(), appContext.getChatService(), appContext.getEventBus());
        }
        if (controllerClass == ChatRoomController.class) {
            return new ChatRoomController(this, appContext.getChatService(), appContext.getEventBus());
        }
        if (controllerClass == NotificationsController.class) {
            return new NotificationsController(this, appContext.getNotificationService(), appContext.getEventBus(),appContext.getChatService(), appContext.getFriendsService());
        }
        if (controllerClass == ContributeController.class) {
            return new ContributeController(this, appContext.getContributionService());
        }
        if (controllerClass == SendVideoController.class) {
            return new SendVideoController(this, appContext.getVideoService());
        }
        if (controllerClass == VideoPlayerController.class) {
            return new VideoPlayerController(this, appContext.getVideoService());
        }
        try {
            return controllerClass.getDeclaredConstructor().newInstance();
        } catch (Exception ex) {
            throw new IllegalStateException("Cannot instantiate controller: " + controllerClass.getName(), ex);
        }
    }
}
