package iwish.client.features.notification.presentation;

import iwish.common.notification.Notification;

/**
 * Chat messages shown on the Notifications screen. They are not saved on the server: the screen builds
 * one entry per direct chat from the unread counts, so a chat with 100 new messages is a single line.
 * An entry reuses the Notification class: a negative id (minus the friend's user id, so it never clashes
 * with a server id), the type CHAT_MESSAGE, and the chat room id as the related id.
 */
final class ChatNotificationItems {
    static final String TYPE = "CHAT_MESSAGE";

    private ChatNotificationItems() {
    }

    static long idFor(int friendId) {
        return -(long) friendId;
    }

    static boolean isChat(Notification item) {
        return item != null && TYPE.equals(item.getType());
    }

    /** The user id of the friend this entry is about. Only for entries where isChat is true. */
    static int friendIdOf(Notification item) {
        return (int) -item.getNotificationId();
    }

    static Notification of(int friendId, int roomId, String friendName, int unread) {
        String name = friendName == null || friendName.isBlank() ? "a friend" : friendName;
        String message = unread == 1
                ? "New message from " + name
                : unread + " new messages from " + name;
        return new Notification(idFor(friendId), TYPE, message, false, Long.valueOf(roomId));
    }
}
