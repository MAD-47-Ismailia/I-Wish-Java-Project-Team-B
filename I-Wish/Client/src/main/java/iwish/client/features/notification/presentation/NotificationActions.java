package iwish.client.features.notification.presentation;

final class NotificationActions {
    private NotificationActions() {
    }

    private static final java.util.Set<String> ACTIONABLE = java.util.Set.of(
            "FRIEND_REQUEST", "FRIEND_ACCEPTED", "GIFT_COMPLETED", "GIFT_RECEIVED", "CONTRIBUTION_ADDED",
            ChatNotificationItems.TYPE);

    /** Only types with a real destination get a button; a button that leads nowhere is just noise. */
    static boolean hasAction(String type) {
        return type != null && ACTIONABLE.contains(type);
    }

    static String timeAgo(long createdAtMillis, long nowMillis) {
        if (createdAtMillis <= 0) {
            return "";
        }
        long minutes = Math.max(0, (nowMillis - createdAtMillis) / 60_000);
        if (minutes < 1) {
            return "just now";
        }
        if (minutes < 60) {
            return minutes + " min ago";
        }
        long hours = minutes / 60;
        if (hours < 24) {
            return hours + (hours == 1 ? " hour ago" : " hours ago");
        }
        long days = hours / 24;
        return days + (days == 1 ? " day ago" : " days ago");
    }
}
