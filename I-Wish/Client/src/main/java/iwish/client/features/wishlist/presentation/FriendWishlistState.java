package iwish.client.features.wishlist.presentation;

import iwish.common.wishlist.FriendWishItem;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

public final class FriendWishlistState {

    private final ObservableList<FriendWishItem> items = FXCollections.observableArrayList();
    private final BooleanProperty busy = new SimpleBooleanProperty(false);
    private final StringProperty statusText = new SimpleStringProperty("");
    private final BooleanProperty statusIsError = new SimpleBooleanProperty(false);

    public void setItems(List<FriendWishItem> wishItems) {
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

    public static BigDecimal remainingFor(FriendWishItem item) {
        if (item == null || item.getTargetPrice() == null) {
            return BigDecimal.ZERO;
        }
        BigDecimal collected = item.getCollected() == null ? BigDecimal.ZERO : item.getCollected();
        BigDecimal remaining = item.getTargetPrice().subtract(collected);
        return remaining.signum() > 0 ? remaining : BigDecimal.ZERO;
    }

    public static double progressFor(FriendWishItem item) {
        if (item == null || item.getTargetPrice() == null || item.getTargetPrice().signum() <= 0) {
            return 0.0;
        }
        BigDecimal collected = item.getCollected() == null ? BigDecimal.ZERO : item.getCollected();
        double ratio = collected.divide(item.getTargetPrice(), 4, RoundingMode.HALF_UP).doubleValue();
        return Math.max(0.0, Math.min(1.0, ratio));
    }

    public ObservableList<FriendWishItem> getItems() {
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
