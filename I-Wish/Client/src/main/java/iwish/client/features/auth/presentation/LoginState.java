package iwish.client.features.auth.presentation;

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;


public final class LoginState {

    private final StringProperty email = new SimpleStringProperty("");
    private final StringProperty emailError = new SimpleStringProperty("");
    private final StringProperty passwordError = new SimpleStringProperty("");
    private final StringProperty formError = new SimpleStringProperty("");
    private final BooleanProperty showPassword = new SimpleBooleanProperty(false);
    private final BooleanProperty busy = new BooleanPropertyBaseDefault(false);
    private final BooleanProperty connectionFailed = new SimpleBooleanProperty(false);

    public StringProperty emailProperty() {
        return email;
    }

    public StringProperty emailErrorProperty() {
        return emailError;
    }

    public StringProperty passwordErrorProperty() {
        return passwordError;
    }

    public StringProperty formErrorProperty() {
        return formError;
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

    private static final class BooleanPropertyBaseDefault extends SimpleBooleanProperty {
        private BooleanPropertyBaseDefault(boolean initial) {
            super(initial);
        }
    }
}
