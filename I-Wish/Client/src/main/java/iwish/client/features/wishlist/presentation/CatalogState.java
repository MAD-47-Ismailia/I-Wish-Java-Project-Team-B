package iwish.client.features.wishlist.presentation;

import iwish.common.wishlist.CatalogProduct;
import iwish.common.wishlist.MyWishItem;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.ObservableSet;
import javafx.collections.transformation.FilteredList;

public final class CatalogState {

    public static final String ALL_CATEGORIES = "All";

    private final ObservableList<CatalogProduct> items = FXCollections.observableArrayList();
    private final FilteredList<CatalogProduct> visibleItems = new FilteredList<>(items);
    private final ObservableList<String> categories = FXCollections.observableArrayList(ALL_CATEGORIES);
    private final ObservableSet<Integer> wishlistProductIds = FXCollections.observableSet(new HashSet<>());
    private final StringProperty searchQuery = new SimpleStringProperty("");
    private final StringProperty selectedCategory = new SimpleStringProperty(ALL_CATEGORIES);
    private final BooleanProperty busy = new SimpleBooleanProperty(false);
    private final StringProperty statusText = new SimpleStringProperty("");
    private final BooleanProperty statusIsError = new SimpleBooleanProperty(false);

    public CatalogState() {
        searchQuery.addListener((obs, oldValue, newValue) -> updatePredicate());
        selectedCategory.addListener((obs, oldValue, newValue) -> updatePredicate());
    }

    public void setCatalog(List<CatalogProduct> catalog, List<MyWishItem> mine) {
        List<CatalogProduct> safeCatalog = catalog == null ? List.of() : catalog;
        items.setAll(safeCatalog);

        Set<String> sortedCategories = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (CatalogProduct product : safeCatalog) {
            if (product != null && product.getCategoryName() != null && !product.getCategoryName().isBlank()) {
                sortedCategories.add(product.getCategoryName().trim());
            }
        }
        List<String> nextCategories = new ArrayList<>();
        nextCategories.add(ALL_CATEGORIES);
        nextCategories.addAll(sortedCategories);
        categories.setAll(nextCategories);
        if (!hasCategoryIgnoreCase(nextCategories, selectedCategory.get())) {
            selectedCategory.set(ALL_CATEGORIES);
        }

        Set<Integer> ids = new HashSet<>();
        if (mine != null) {
            for (MyWishItem item : mine) {
                ids.add(item.getProductId());
            }
        }
        wishlistProductIds.clear();
        wishlistProductIds.addAll(ids);
        updatePredicate();
    }

    public void setSearchQuery(String query) {
        searchQuery.set(query == null ? "" : query);
    }

    public void setSelectedCategory(String category) {
        selectedCategory.set(category == null || category.isBlank() ? ALL_CATEGORIES : category.trim());
    }

    public void clearFilters() {
        searchQuery.set("");
        selectedCategory.set(ALL_CATEGORIES);
    }

    public boolean hasActiveFilter() {
        String query = searchQuery.get();
        String category = selectedCategory.get();
        return (query != null && !query.isBlank())
                || (category != null && !ALL_CATEGORIES.equalsIgnoreCase(category.trim()));
    }

    private void updatePredicate() {
        String rawQuery = searchQuery.get();
        String query = rawQuery == null ? "" : rawQuery.trim().toLowerCase(Locale.ROOT);
        String rawCategory = selectedCategory.get();
        String category = rawCategory == null || rawCategory.isBlank() ? ALL_CATEGORIES : rawCategory.trim();
        boolean allCategories = ALL_CATEGORIES.equalsIgnoreCase(category);

        if (query.isEmpty() && allCategories) {
            visibleItems.setPredicate(null);
            return;
        }
        visibleItems.setPredicate(product -> {
            if (product == null) {
                return false;
            }
            if (!allCategories && (product.getCategoryName() == null
                    || !category.equalsIgnoreCase(product.getCategoryName().trim()))) {
                return false;
            }
            if (query.isEmpty()) {
                return true;
            }
            return containsIgnoreCase(product.getName(), query)
                    || containsIgnoreCase(product.getDescription(), query)
                    || containsIgnoreCase(product.getCategoryName(), query);
        });
    }

    private static boolean hasCategoryIgnoreCase(List<String> list, String target) {
        if (target == null || target.isBlank()) {
            return true;
        }
        for (String entry : list) {
            if (entry.equalsIgnoreCase(target.trim())) {
                return true;
            }
        }
        return false;
    }

    private static boolean containsIgnoreCase(String value, String lowerQuery) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(lowerQuery);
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

    public ObservableList<CatalogProduct> getVisibleItems() {
        return visibleItems;
    }

    public ObservableList<String> getCategories() {
        return categories;
    }

    public ObservableSet<Integer> getWishlistProductIds() {
        return wishlistProductIds;
    }

    public StringProperty searchQueryProperty() {
        return searchQuery;
    }

    public StringProperty selectedCategoryProperty() {
        return selectedCategory;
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
