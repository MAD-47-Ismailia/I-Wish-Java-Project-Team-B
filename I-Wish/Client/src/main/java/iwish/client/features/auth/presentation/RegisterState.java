package iwish.client.features.auth.presentation;

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;


public final class RegisterState {

    private final StringProperty fullName = new SimpleStringProperty("");
    private final StringProperty email = new SimpleStringProperty("");
    private final StringProperty fullNameError = new SimpleStringProperty("");
    private final StringProperty emailError = new SimpleStringProperty("");
    private final StringProperty passwordError = new SimpleStringProperty("");
    private final StringProperty confirmPasswordError = new SimpleStringProperty("");
    private final StringProperty statusMessage = new SimpleStringProperty("");
    private final BooleanProperty statusSuccess = new SimpleBooleanProperty(false);
    private final BooleanProperty showPassword = new SimpleBooleanProperty(false);
    private final BooleanProperty busy = new SimpleBooleanProperty(false);
    private final BooleanProperty connectionFailed = new SimpleBooleanProperty(false);

    public StringProperty fullNameProperty() {
        return fullName;
    }

    public StringProperty emailProperty() {
        return email;
    }

    public StringProperty fullNameErrorProperty() {
        return fullNameError;
    }

    public StringProperty emailErrorProperty() {
        return emailError;
    }

    public StringProperty passwordErrorProperty() {
        return passwordError;
    }

    public StringProperty confirmPasswordErrorProperty() {
        return confirmPasswordError;
    }

    public StringProperty statusMessageProperty() {
        return statusMessage;
    }

    public BooleanProperty statusSuccessProperty() {
        return statusSuccess;
    }

    public BooleanProperty showPasswordProperty() {
        return showPassword;
    }

    public BooleanProperty busyProperty() {
        return busy;
    }

    public BooleanProperty connectionFailedProperty() {
        return connectionFailed;
    }
}
