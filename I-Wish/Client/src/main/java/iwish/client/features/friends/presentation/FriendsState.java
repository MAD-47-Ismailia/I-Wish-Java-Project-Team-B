package iwish.client.features.friends.presentation;

import iwish.client.features.friends.application.Friend;
import java.util.List;
import java.util.Locale;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;

public final class FriendsState {

    private final ObservableList<Friend> friends = FXCollections.observableArrayList();
    private final FilteredList<Friend> visibleFriends = new FilteredList<>(friends);
    private final StringProperty searchText = new SimpleStringProperty("");
    private final StringProperty error = new SimpleStringProperty("");
    private final BooleanProperty busy = new SimpleBooleanProperty(false);

    public FriendsState() {
        searchText.addListener((obs, oldText, newText) -> applySearch(newText));
    }

    public void setFriends(List<Friend> newFriends) {
        friends.setAll(newFriends);
    }

    public Friend setOnline(int userId, boolean online) {
        for (int i = 0; i < friends.size(); i++) {
            Friend current = friends.get(i);
            if (current.userId() == userId) {
                if (current.online() == online) {
                    return null;
                }
                Friend updated = new Friend(
                        current.userId(), current.displayName(), current.email(), online, current.avatar());
                friends.set(i, updated);
                return updated;
            }
        }
        return null;
    }

    public long onlineCount() {
        return friends.stream().filter(Friend::online).count();
    }

    private void applySearch(String text) {
        String query = text == null ? "" : text.strip().toLowerCase(Locale.ROOT);
        if (query.isEmpty()) {
            visibleFriends.setPredicate(null);
        } else {
            visibleFriends.setPredicate(friend -> friend.displayName().toLowerCase(Locale.ROOT).contains(query)
                    || friend.email().toLowerCase(Locale.ROOT).contains(query));
        }
    }

    public ObservableList<Friend> getVisibleFriends() {
        return visibleFriends;
    }

    public StringProperty searchTextProperty() {
        return searchText;
    }

    public StringProperty errorProperty() {
        return error;
    }

    public BooleanProperty busyProperty() {
        return busy;
    }
}
