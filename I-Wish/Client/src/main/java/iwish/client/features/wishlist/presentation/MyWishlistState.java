package iwish.client.features.wishlist.presentation;

import iwish.common.wishlist.MyWishItem;
import java.util.List;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

public final class MyWishlistState {

    private final ObservableList<MyWishItem> items = FXCollections.observableArrayList();
    private final BooleanProperty busy = new SimpleBooleanProperty(false);
    private final StringProperty statusText = new SimpleStringProperty("");
    private final BooleanProperty statusIsError = new SimpleBooleanProperty(false);

    public void setItems(List<MyWishItem> wishItems) {
        items.setAll(wishItems == null ? List.of() : wishItems);
    }

    public void setSuccess(String message) {
        statusIsError.set(false);
        statusText.set(message == null ? "" : message);
    }

    public void setError(String message) {
        statusIsError.set(true);
        statusText.set(message == null ? "" : message);
    }

    public ObservableList<MyWishItem> getItems() {
        return items;
    }

    public BooleanProperty busyProperty() {
        return busy;
    }

    public StringProperty statusTextProperty() {
        return statusText;
    }

    public BooleanProperty statusIsErrorProperty() {
        return statusIsError;
    }
}
