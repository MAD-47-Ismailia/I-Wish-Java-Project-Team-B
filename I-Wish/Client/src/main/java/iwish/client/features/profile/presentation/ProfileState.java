package iwish.client.features.profile.presentation;

import iwish.common.auth.User;
import java.time.LocalDate;
import java.util.Arrays;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

public final class ProfileState {

    private final StringProperty fullName = new SimpleStringProperty("");
    private final StringProperty email = new SimpleStringProperty("");
    private final ObjectProperty<byte[]> avatarBytes = new SimpleObjectProperty<>(null);
    private final BooleanProperty hasAvatar = new SimpleBooleanProperty(false);
    private final ObjectProperty<LocalDate> birthDate = new SimpleObjectProperty<>(null);
    private final BooleanProperty busy = new SimpleBooleanProperty(false);
    private final StringProperty errorMessage = new SimpleStringProperty("");
    private final StringProperty birthDateError = new SimpleStringProperty("");
    private final StringProperty statusMessage = new SimpleStringProperty("");

    public void applyUser(User user) {
        if (user == null) {
            fullName.set("");
            email.set("");
            setAvatarBytes(null);
            birthDate.set(null);
            return;
        }
        fullName.set(user.getFullName());
        email.set(user.getEmail());
        setAvatarBytes(user.getAvatar());
        birthDate.set(user.getBirthDate());
    }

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

    public ObjectProperty<byte[]> avatarBytesProperty() {
        return avatarBytes;
    }

    public BooleanProperty hasAvatarProperty() {
        return hasAvatar;
    }

    public ObjectProperty<LocalDate> birthDateProperty() {
        return birthDate;
    }

    public BooleanProperty busyProperty() {
        return busy;
    }

    public StringProperty errorMessageProperty() {
        return errorMessage;
    }

    public StringProperty birthDateErrorProperty() {
        return birthDateError;
    }

    public StringProperty statusMessageProperty() {
        return statusMessage;
    }
}
