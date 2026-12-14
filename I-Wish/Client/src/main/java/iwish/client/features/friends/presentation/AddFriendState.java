package iwish.client.features.friends.presentation;

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

public final class AddFriendState {

    private final StringProperty email = new SimpleStringProperty("");
    private final StringProperty error = new SimpleStringProperty("");
    private final StringProperty info = new SimpleStringProperty("");
    private final BooleanProperty busy = new SimpleBooleanProperty(false);

    public void showError(String message) {
        info.set("");
        error.set(message == null ? "" : message);
    }

    public void showSent(String sentTo) {
        error.set("");
        info.set("Friend request sent to " + sentTo + ".");
        email.set("");
    }

    public void showNowFriends(String friendEmail) {
        error.set("");
        info.set(friendEmail + " had already sent you a request. You are now friends.");
        email.set("");
    }

    public StringProperty emailProperty() {
        return email;
    }

    public StringProperty errorProperty() {
        return error;
    }

    public StringProperty infoProperty() {
        return info;
    }

    public BooleanProperty busyProperty() {
        return busy;
    }
}
