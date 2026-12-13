package iwish.client.features.wishlist.presentation;

import iwish.common.wishlist.CatalogProduct;
import iwish.common.wishlist.MyWishItem;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.ObservableSet;

public final class CatalogState {

    private final ObservableList<CatalogProduct> items = FXCollections.observableArrayList();
    private final ObservableSet<Integer> wishlistProductIds = FXCollections.observableSet(new HashSet<>());
    private final BooleanProperty busy = new SimpleBooleanProperty(false);
    private final StringProperty statusText = new SimpleStringProperty("");
    private final BooleanProperty statusIsError = new SimpleBooleanProperty(false);

    public void setCatalog(List<CatalogProduct> catalog, List<MyWishItem> mine) {
        items.setAll(catalog == null ? List.of() : catalog);
        Set<Integer> ids = new HashSet<>();
        if (mine != null) {
            for (MyWishItem item : mine) {
                ids.add(item.getProductId());
            }
        }
        wishlistProductIds.clear();
        wishlistProductIds.addAll(ids);
    }

    public void markAdded(int productId) {
        wishlistProductIds.add(productId);
    }

    public boolean isInWishlist(int productId) {
        return wishlistProductIds.contains(productId);
    }

    public void setSuccess(String message) {
        statusIsError.set(false);
        statusText.set(message == null ? "" : message);
    }

    public void setError(String message) {
        statusIsError.set(true);
        statusText.set(message == null ? "" : message);
    }

    public ObservableList<CatalogProduct> getItems() {
        return items;
    }

    public ObservableSet<Integer> getWishlistProductIds() {
        return wishlistProductIds;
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
