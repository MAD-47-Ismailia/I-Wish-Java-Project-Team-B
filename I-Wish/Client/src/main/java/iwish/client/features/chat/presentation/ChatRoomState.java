package iwish.client.features.chat.presentation;

import iwish.common.chat.ChatMessage;
import iwish.common.chat.ChatRoom;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

public final class ChatRoomState {

    private final ObjectProperty<ChatRoom> room = new SimpleObjectProperty<>();
    private final IntegerProperty currentUserId = new SimpleIntegerProperty();
    private final Map<Integer, String> memberNames = new HashMap<>();
    private final StringProperty title = new SimpleStringProperty("");
    private final BooleanProperty online = new SimpleBooleanProperty(false);
    private final ObservableList<ChatMessage> messages = FXCollections.observableArrayList();
    private final StringProperty draft = new SimpleStringProperty("");
    private final StringProperty error = new SimpleStringProperty("");
    private final BooleanProperty busy = new SimpleBooleanProperty(false);
    private final BooleanProperty hasOlder = new SimpleBooleanProperty(false);
    private final BooleanProperty loadingOlder = new SimpleBooleanProperty(false);
    private final BooleanProperty readOnly = new SimpleBooleanProperty(false);

    public boolean addMessage(ChatMessage message) {
        ChatRoom current = room.get();
        if (message == null || current == null || message.getRoomId() != current.getRoomId()) {
            return false;
        }
        for (ChatMessage existing : messages) {
            if (existing.getMessageId() == message.getMessageId()) {
                return false;
            }
        }
        messages.add(message);
        return true;
    }

    /**
     * Puts an older page above the current messages, skipping duplicates and other rooms.
     * Returns how many messages were added, so the list can keep its scroll position.
     */
    public int prependOlder(List<ChatMessage> page) {
        ChatRoom current = room.get();
        if (page == null || current == null) {
            return 0;
        }
        List<ChatMessage> older = new ArrayList<>();
        for (ChatMessage message : page) {
            if (message != null && message.getRoomId() == current.getRoomId() && !contains(message.getMessageId())) {
                older.add(message);
            }
        }
        messages.addAll(0, older);
        return older.size();
    }

    /** The id to pass as "before" when asking for the previous page, or null when the list is empty. */
    public Long oldestMessageId() {
        if (messages.isEmpty()) {
            return null;
        }
        return messages.get(0).getMessageId();
    }

    /** Shows a message as deleted (no text) after the server accepted the delete. */
    public void markDeleted(long messageId) {
        for (int i = 0; i < messages.size(); i++) {
            ChatMessage existing = messages.get(i);
            if (existing.getMessageId() == messageId) {
                messages.set(i, new ChatMessage(existing.getMessageId(), existing.getRoomId(),
                        existing.getSenderId(), "", existing.getSentAt(), true));
                return;
            }
        }
    }

    /** Empties the conversation after "Delete chat". */
    public void clearMessages() {
        messages.clear();
        hasOlder.set(false);
    }

    /** Shows a message as deleted when the server says someone else deleted it. Only for this room. */
    public void markDeleted(int roomId, long messageId) {
        ChatRoom current = room.get();
        if (current != null && current.getRoomId() == roomId) {
            markDeleted(messageId);
        }
    }

    public boolean knowsMember(int userId) {
        return memberNames.containsKey(userId);
    }

    private boolean contains(long messageId) {
        for (ChatMessage existing : messages) {
            if (existing.getMessageId() == messageId) {
                return true;
            }
        }
        return false;
    }

    public String nameOf(int userId) {
        return memberNames.getOrDefault(userId, "Friend");
    }

    public void setMemberNames(Map<Integer, String> names) {
        memberNames.clear();
        memberNames.putAll(names);
    }

    public ObjectProperty<ChatRoom> roomProperty() {
        return room;
    }

    public IntegerProperty currentUserIdProperty() {
        return currentUserId;
    }

    public StringProperty titleProperty() {
        return title;
    }

    public BooleanProperty onlineProperty() {
        return online;
    }

    public ObservableList<ChatMessage> getMessages() {
        return messages;
    }

    public StringProperty draftProperty() {
        return draft;
    }

    public StringProperty errorProperty() {
        return error;
    }

    public BooleanProperty busyProperty() {
        return busy;
    }

    public BooleanProperty hasOlderProperty() {
        return hasOlder;
    }

    /** True when the secret chat's gift is bought: the input is disabled and nothing can be sent. */
    public BooleanProperty readOnlyProperty() {
        return readOnly;
    }

    public BooleanProperty loadingOlderProperty() {
        return loadingOlder;
    }
}
