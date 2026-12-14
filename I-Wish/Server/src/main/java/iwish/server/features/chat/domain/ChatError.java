package iwish.server.features.chat.domain;

public enum ChatError {
    NOT_FOUND,
    NOT_FRIENDS,
    CANNOT_CHAT_WITH_SELF,
    INVALID_MESSAGE,
    /** The secret chat's wish item is bought: the room can be read but nobody can send. */
    ROOM_READ_ONLY,
    /** Only secret gift chats can be left. */
    CANNOT_LEAVE
}
