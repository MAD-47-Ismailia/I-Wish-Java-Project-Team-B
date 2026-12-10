package iwish.client.core.navigation;

/**
 * Application screens and their absolute FXML classpath locations.
 */
public enum Screen {
    LOGIN("/iwish/client/features/auth/presentation/LoginView.fxml"),
    REGISTER("/iwish/client/features/auth/presentation/RegisterView.fxml");

    private final String fxmlPath;

    Screen(String fxmlPath) {
        this.fxmlPath = fxmlPath;
    }

    public String getFxmlPath() {
        return fxmlPath;
    }
}
