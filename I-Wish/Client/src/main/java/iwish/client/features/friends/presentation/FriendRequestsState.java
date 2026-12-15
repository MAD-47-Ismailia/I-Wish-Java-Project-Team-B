package iwish.client.features.friends.presentation;

import iwish.client.features.friends.application.FriendRequest;
import java.util.List;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

public final class FriendRequestsState {

    private final ObservableList<FriendRequest> requests = FXCollections.observableArrayList();
    private final StringProperty error = new SimpleStringProperty("");
    private final StringProperty info = new SimpleStringProperty("");
    private final BooleanProperty busy = new SimpleBooleanProperty(false);

    public void setRequests(List<FriendRequest> newRequests) {
        requests.setAll(newRequests);
    }

    public ObservableList<FriendRequest> getRequests() {
        return requests;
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
