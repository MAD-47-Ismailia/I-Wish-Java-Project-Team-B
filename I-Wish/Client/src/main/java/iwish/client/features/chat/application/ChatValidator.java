package iwish.client.features.chat.application;

public final class ChatValidator {

    public static final int MAX_CHAT_LENGTH = 1000;

    public static final String MSG_EMPTY = "Write a message first.";
    public static final String MSG_TOO_LONG = "Messages can be at most " + MAX_CHAT_LENGTH + " characters.";

    public String normalize(String body) {
        return body == null ? "" : body.strip();
    }

   
    public String validateMessage(String body) {
        String normalized = normalize(body);
        if (normalized.isEmpty()) {
            return MSG_EMPTY;
        }
        if (normalized.length() > MAX_CHAT_LENGTH) {
            return MSG_TOO_LONG;
        }
        return null;
    }

    public int remainingCharacters(String body) {
        return MAX_CHAT_LENGTH - normalize(body).length();
    }
}
