package iwish.client.features.chat.application;

import iwish.client.core.SessionHolder;
import iwish.client.core.network.ServerTransport;
import iwish.client.core.network.ServiceException;
import iwish.common.auth.User;
import iwish.common.chat.ChatMessage;
import iwish.common.chat.ChatRoom;
import iwish.common.chat.ChatRoomSummary;
import iwish.common.chat.DeleteChatRequest;
import iwish.common.chat.DeleteMessageRequest;
import iwish.common.chat.JoinSecretChatRequest;
import iwish.common.chat.LeaveChatRequest;
import iwish.common.chat.ListMessagesRequest;
import iwish.common.chat.OpenDirectChatRequest;
import iwish.common.chat.SendMessageRequest;
import iwish.common.protocol.ErrorCode;
import iwish.common.protocol.MessageType;
import iwish.common.protocol.Request;
import iwish.common.protocol.Response;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public final class ChatService {

    /** How many messages the server returns per page (oldest first). */
    public static final int PAGE_SIZE = 100;

    public static final String MSG_ROOM_NOT_FOUND = "This chat is not available.";
    public static final String MSG_NOT_FRIENDS = "You can only chat with your friends.";
    public static final String MSG_INVALID_MESSAGE = "Messages must be 1 to 1000 characters.";
    public static final String MSG_ROOM_READ_ONLY = "This gift was already bought, so this chat is read-only.";
    public static final String MSG_NOT_SIGNED_IN = "Please sign in first.";
    public static final String MSG_SERVER_ERROR = "Something went wrong on the server. Please try again.";

    private final ServerTransport connection;
    private final SessionHolder sessionHolder;

    public ChatService(ServerTransport connection, SessionHolder sessionHolder) {
        this.connection = Objects.requireNonNull(connection, "connection");
        this.sessionHolder = Objects.requireNonNull(sessionHolder, "sessionHolder");
    }

    public ChatRoom openDirectChat(int friendId) {
        Response response = connection.send(Request.of(
                MessageType.CHAT_OPEN_DIRECT, new OpenDirectChatRequest(friendId)));
        return readRoom(response);
    }

    public ChatRoom joinSecretChat(int wishItemId) {
        Response response = connection.send(Request.of(
                MessageType.CHAT_JOIN_SECRET, new JoinSecretChatRequest(wishItemId)));
        return readRoom(response);
    }

    public List<ChatMessage> listMessages(int roomId, Long beforeMessageId) {
        Response response = connection.send(Request.of(
                MessageType.CHAT_LIST_MESSAGES, new ListMessagesRequest(roomId, beforeMessageId)));
        checkSuccess(response);
        if (!(response.getPayload() instanceof List<?> items)) {
            throw new ServiceException(ErrorCode.SERVER_ERROR, MSG_SERVER_ERROR);
        }
        List<ChatMessage> messages = new ArrayList<>();
        for (Object item : items) {
            if (item instanceof ChatMessage message) {
                messages.add(message);
            }
        }
        return messages;
    }

    /** Unread counts and online status of the user's direct chats, one entry per room. */
    public List<ChatRoomSummary> listRoomSummaries() {
        Response response = connection.send(Request.of(MessageType.CHAT_LIST_ROOMS, null));
        checkSuccess(response);
        if (!(response.getPayload() instanceof List<?> items)) {
            throw new ServiceException(ErrorCode.SERVER_ERROR, MSG_SERVER_ERROR);
        }
        List<ChatRoomSummary> summaries = new ArrayList<>();
        for (Object item : items) {
            if (item instanceof ChatRoomSummary summary) {
                summaries.add(summary);
            }
        }
        return summaries;
    }

    /** Tells the server the user has seen everything in the room. */
    public void markRoomRead(int roomId) {
        Response response = connection.send(Request.of(MessageType.CHAT_MARK_READ, Integer.valueOf(roomId)));
        checkSuccess(response);
    }

    public ChatMessage sendMessage(int roomId, String body) {
        Response response = connection.send(Request.of(
                MessageType.CHAT_SEND_MESSAGE, new SendMessageRequest(roomId, body)));
        checkSuccess(response);
        if (!(response.getPayload() instanceof ChatMessage message)) {
            throw new ServiceException(ErrorCode.SERVER_ERROR, MSG_SERVER_ERROR);
        }
        return message;
    }

    /** Deletes one of the user's own messages (it stays in the chat as a deleted message). */
    public void deleteMessage(int roomId, long messageId) {
        Response response = connection.send(Request.of(
                MessageType.CHAT_DELETE_MESSAGE, new DeleteMessageRequest(roomId, messageId)));
        checkSuccess(response);
    }

    /** Clears the room's history for this user only. The other person keeps their copy. */
    public void deleteChat(int roomId) {
        Response response = connection.send(Request.of(
                MessageType.CHAT_DELETE_CHAT, new DeleteChatRequest(roomId)));
        checkSuccess(response);
    }

    /**
     * Leaves a secret gift chat. With clearHistory the messages so far stay hidden if the user joins
     * again later. The server stops sending this user the room's live messages.
     */
    public void leaveSecretChat(int roomId, boolean clearHistory) {
        Response response = connection.send(Request.of(
                MessageType.CHAT_LEAVE_SECRET, new LeaveChatRequest(roomId, clearHistory)));
        checkSuccess(response);
    }

    public int currentUserId() {
        Optional<User> user = sessionHolder.getCurrentUser();
        if (user.isEmpty()) {
            return 0;
        }
        return user.get().getId();
    }

    private static ChatRoom readRoom(Response response) {
        checkSuccess(response);
        if (!(response.getPayload() instanceof ChatRoom room)) {
            throw new ServiceException(ErrorCode.SERVER_ERROR, MSG_SERVER_ERROR);
        }
        return room;
    }

    private static void checkSuccess(Response response) {
        if (response.isSuccess()) {
            return;
        }
        ErrorCode code = response.getError();
        if (code == null) {
            throw new ServiceException(ErrorCode.SERVER_ERROR, MSG_SERVER_ERROR);
        }
        switch (code) {
            case NOT_FOUND:
                throw new ServiceException(code, MSG_ROOM_NOT_FOUND);
            case NOT_FRIENDS:
                throw new ServiceException(code, MSG_NOT_FRIENDS);
            case VALIDATION_FAILED:
                throw new ServiceException(code, MSG_INVALID_MESSAGE);
            case ROOM_READ_ONLY:
                throw new ServiceException(code, MSG_ROOM_READ_ONLY);
            case NOT_AUTHENTICATED:
                throw new ServiceException(code, MSG_NOT_SIGNED_IN);
            default:
                throw new ServiceException(code, MSG_SERVER_ERROR);
        }
    }
}
