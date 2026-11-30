package iwish.client;

import javafx.application.Application;

/**
 * Main class of the executable JAR. It must NOT extend Application,
 * otherwise the fat JAR fails with "JavaFX runtime components are missing".
 */
public class Launcher {

    public static void main(String[] args) {
        Application.launch(ClientApp.class, args);
    }
}
