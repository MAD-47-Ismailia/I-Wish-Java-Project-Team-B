package iwish.client.features.notification.presentation;

import iwish.common.notification.Notification;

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
