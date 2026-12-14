package iwish.server.features.chat.domain;

public enum ChatError {
    NOT_FOUND,
    NOT_FRIENDS,
    CANNOT_CHAT_WITH_SELF,
    INVALID_MESSAGE,
    ROOM_READ_ONLY,
    CANNOT_LEAVE
}
