module com.mycompany.server {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.sql;

    opens com.mycompany.server to javafx.fxml;
    exports com.mycompany.server;
}
