package iwish.client;

/**
 * Plain launcher class so shaded client JARs start JavaFX without module-path errors.
 */
public final class Launcher {

    private Launcher() {
    }

    public static void main(String[] args) {
        ClientApp.main(args);
    }
}
