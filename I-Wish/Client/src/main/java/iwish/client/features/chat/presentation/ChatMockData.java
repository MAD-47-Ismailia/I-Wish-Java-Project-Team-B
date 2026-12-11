package iwish.client.features.chat.presentation;

import iwish.common.chat.ChatMessage;
import iwish.common.chat.ChatRoom;
import iwish.common.chat.ChatRoomType;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

final class ChatMockData {

    static final int CURRENT_USER_ID = 1;
    private static final int MARIAM = 2;
    private static final int ABDELRAHMAN = 3;
    private static final int ESLAM = 4;
    private static final int DIRECT_ROOM_ID = 10;
    private static final int SECRET_ROOM_ID = 11;

    private ChatMockData() {
    }

    static List<ChatContact> contacts() {
        return List.of(
                new ChatContact(MARIAM, "Mariam", true),
                new ChatContact(ABDELRAHMAN, "Abdelrahman", true),
                new ChatContact(ESLAM, "Eslam", false),
                new ChatContact(5, "Sara", false));
    }

    static Map<Integer, String> names() {
        return Map.of(MARIAM, "Mariam", ABDELRAHMAN, "Abdelrahman", ESLAM, "Eslam");
    }

    static ChatRoom directRoom() {
        return new ChatRoom(DIRECT_ROOM_ID, ChatRoomType.DIRECT, MARIAM, null);
    }

    static ChatRoom secretRoom() {
        return new ChatRoom(SECRET_ROOM_ID, ChatRoomType.GIFT_SECRET, null, 7);
    }

    static List<ChatMessage> history() {
        Instant now = Instant.now();
        return List.of(
                new ChatMessage(1, DIRECT_ROOM_ID, MARIAM, "Hi! Did you see Eslam's updated wish list?",
                        now.minus(30, ChronoUnit.MINUTES), false),
                new ChatMessage(2, DIRECT_ROOM_ID, CURRENT_USER_ID, "Yes, the headphones look nice.",
                        now.minus(28, ChronoUnit.MINUTES), false));
    }

    static List<ChatMessage> secretHistory() {
        Instant now = Instant.now();
        return List.of(
                new ChatMessage(3, SECRET_ROOM_ID, ABDELRAHMAN,
                        "I just contributed the last EGP 2700! Who is uploading the celebration video?",
                        now.minus(20, ChronoUnit.MINUTES), false),
                new ChatMessage(4, SECRET_ROOM_ID, CURRENT_USER_ID, "Awesome! I can pick it up tomorrow.",
                        now.minus(18, ChronoUnit.MINUTES), false),
                new ChatMessage(5, SECRET_ROOM_ID, MARIAM, "ready!", now.minus(16, ChronoUnit.MINUTES), false));
    }
}
