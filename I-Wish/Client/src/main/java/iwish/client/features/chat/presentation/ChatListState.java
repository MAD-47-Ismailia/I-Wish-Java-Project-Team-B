package iwish.client.features.chat.presentation;

import java.util.List;
import java.util.Locale;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;

public final class ChatListState {

    private final ObservableList<ChatContact> contacts = FXCollections.observableArrayList();
    private final FilteredList<ChatContact> visibleContacts = new FilteredList<>(contacts);
    private final StringProperty searchText = new SimpleStringProperty("");
    private final StringProperty error = new SimpleStringProperty("");
    private final BooleanProperty busy = new SimpleBooleanProperty(false);

    public ChatListState() {
        searchText.addListener((obs, oldText, newText) -> applySearch(newText));
    }

    public void setContacts(List<ChatContact> newContacts) {
        contacts.setAll(newContacts);
    }

    public int onlineCount() {
        int count = 0;
        for (ChatContact contact : contacts) {
            if (contact.online()) {
                count++;
            }
        }
        return count;
    }

    private void applySearch(String text) {
        String query = text == null ? "" : text.strip().toLowerCase(Locale.ROOT);
        if (query.isEmpty()) {
            visibleContacts.setPredicate(null);
        } else {
            visibleContacts.setPredicate(
                    contact -> contact.displayName().toLowerCase(Locale.ROOT).contains(query));
        }
    }

    public ObservableList<ChatContact> getVisibleContacts() {
        return visibleContacts;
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
