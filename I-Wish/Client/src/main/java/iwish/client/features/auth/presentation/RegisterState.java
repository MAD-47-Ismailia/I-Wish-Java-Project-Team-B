package iwish.client.features.auth.presentation;

import java.time.LocalDate;
import java.util.Arrays;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

public final class RegisterState {

    private final StringProperty fullName = new SimpleStringProperty("");
    private final StringProperty email = new SimpleStringProperty("");
    private final ObjectProperty<LocalDate> birthDate = new SimpleObjectProperty<>(null);
    private final ObjectProperty<byte[]> avatarBytes = new SimpleObjectProperty<>(null);
    private final BooleanProperty hasAvatar = new SimpleBooleanProperty(false);
    private final StringProperty fullNameError = new SimpleStringProperty("");
    private final StringProperty emailError = new SimpleStringProperty("");
    private final StringProperty birthDateError = new SimpleStringProperty("");
    private final StringProperty avatarError = new SimpleStringProperty("");
    private final StringProperty passwordError = new SimpleStringProperty("");
    private final StringProperty confirmPasswordError = new SimpleStringProperty("");
    private final StringProperty statusMessage = new SimpleStringProperty("");
    private final BooleanProperty statusSuccess = new SimpleBooleanProperty(false);
    private final BooleanProperty showPassword = new SimpleBooleanProperty(false);
    private final BooleanProperty busy = new SimpleBooleanProperty(false);
    private final BooleanProperty connectionFailed = new SimpleBooleanProperty(false);

    public void setAvatarBytes(byte[] bytes) {
        byte[] copy = bytes == null || bytes.length == 0 ? null : Arrays.copyOf(bytes, bytes.length);
        avatarBytes.set(copy);
        hasAvatar.set(copy != null);
    }

    public StringProperty fullNameProperty() {
        return fullName;
    }

    public StringProperty emailProperty() {
        return email;
    }

    public ObjectProperty<LocalDate> birthDateProperty() {
        return birthDate;
    }

    public ObjectProperty<byte[]> avatarBytesProperty() {
        return avatarBytes;
    }

    public BooleanProperty hasAvatarProperty() {
        return hasAvatar;
    }

    public StringProperty fullNameErrorProperty() {
        return fullNameError;
    }

    public StringProperty emailErrorProperty() {
        return emailError;
    }

    public StringProperty birthDateErrorProperty() {
        return birthDateError;
    }

    public StringProperty avatarErrorProperty() {
        return avatarError;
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
