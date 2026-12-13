package iwish.client.features.profile.presentation;

import iwish.common.auth.User;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Locale;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

public final class ProfileState {

    private static final DateTimeFormatter BIRTH_DATE_FORMAT =
            DateTimeFormatter.ofPattern("d MMMM uuuu", Locale.ENGLISH);

    private final StringProperty fullName = new SimpleStringProperty("");
    private final StringProperty email = new SimpleStringProperty("");
    private final ObjectProperty<byte[]> avatarBytes = new SimpleObjectProperty<>(null);
    private final BooleanProperty hasAvatar = new SimpleBooleanProperty(false);
    private final ObjectProperty<LocalDate> birthDate = new SimpleObjectProperty<>(null);
    private final StringProperty formattedBirthDate = new SimpleStringProperty("Not set");
    private final BooleanProperty birthDateEditable = new SimpleBooleanProperty(true);
    private final StringProperty friendsCountText = new SimpleStringProperty("-");
    private final BooleanProperty friendsLoading = new SimpleBooleanProperty(false);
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
            formattedBirthDate.set("Not set");
            birthDateEditable.set(true);
            return;
        }
        fullName.set(user.getFullName());
        email.set(user.getEmail());
        setAvatarBytes(user.getAvatar());
        LocalDate date = user.getBirthDate();
        birthDate.set(date);
        formattedBirthDate.set(formatBirthDate(date));
        birthDateEditable.set(date == null);
    }

    public static String formatBirthDate(LocalDate date) {
        return date == null ? "Not set" : BIRTH_DATE_FORMAT.format(date);
    }

    public void setFriendsCount(Integer count) {
        friendsLoading.set(false);
        if (count == null || count < 0) {
            friendsCountText.set("-");
        } else {
            friendsCountText.set(count == 1 ? "1 friend" : count + " friends");
        }
    }

    public void setFriendsFailure() {
        friendsLoading.set(false);
        friendsCountText.set("-");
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

    public StringProperty formattedBirthDateProperty() {
        return formattedBirthDate;
    }

    public BooleanProperty birthDateEditableProperty() {
        return birthDateEditable;
    }

    public StringProperty friendsCountTextProperty() {
        return friendsCountText;
    }

    public BooleanProperty friendsLoadingProperty() {
        return friendsLoading;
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
