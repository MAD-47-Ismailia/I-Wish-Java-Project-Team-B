package iwish.client.features.friends.presentation;

import iwish.client.features.friends.application.Birthdays;
import iwish.client.features.friends.application.Friend;
import java.time.LocalDate;
import java.util.List;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

public final class HomeState {

    private final ObservableList<Friend> onlineFriends = FXCollections.observableArrayList();
    private final IntegerProperty friendCount = new SimpleIntegerProperty(0);
    private final IntegerProperty pendingRequestCount = new SimpleIntegerProperty(0);
    private final StringProperty error = new SimpleStringProperty("");
    private final StringProperty birthdayReminder = new SimpleStringProperty("");

    public void apply(List<Friend> friends, int pendingRequests) {
        apply(friends, pendingRequests, LocalDate.now());
    }

    public void apply(List<Friend> friends, int pendingRequests, LocalDate today) {
        birthdayReminder.set(Birthdays.reminderText(friends, today));
        friendCount.set(friends.size());
        pendingRequestCount.set(pendingRequests);
        onlineFriends.setAll(friends.stream().filter(Friend::online).toList());
        error.set("");
    }

    public String pendingRequestsText() {
        int count = pendingRequestCount.get();
        return count == 1 ? "1 pending request" : count + " pending requests";
    }

    public ObservableList<Friend> getOnlineFriends() {
        return onlineFriends;
    }

    public IntegerProperty friendCountProperty() {
        return friendCount;
    }

    public IntegerProperty pendingRequestCountProperty() {
        return pendingRequestCount;
    }

    public StringProperty birthdayReminderProperty() {
        return birthdayReminder;
    }

    public StringProperty errorProperty() {
        return error;
    }
}
