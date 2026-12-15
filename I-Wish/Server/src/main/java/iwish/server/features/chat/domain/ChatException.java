package iwish.server.features.chat.domain;

public class ChatException extends RuntimeException {
    private final ChatError error;

    public ChatException(ChatError error) {
        super(error.name());
        this.error = error;
    }

    public ChatError getError() {
        return error;
    }
}
