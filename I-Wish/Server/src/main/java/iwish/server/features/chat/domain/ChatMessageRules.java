package iwish.server.features.chat.domain;

public final class ChatMessageRules {
    public static final int MAX_LENGTH = 1000;
    
    private ChatMessageRules() {}
    
    public static boolean isValidBody(String body) {
        return body != null && !body.isBlank() && body.length() <= MAX_LENGTH;
    }
}