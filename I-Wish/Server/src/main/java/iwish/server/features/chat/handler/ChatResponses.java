package iwish.server.features.chat.handler;

import iwish.common.chat.ChatRoom;
import iwish.common.chat.ChatRoomType;
import iwish.common.protocol.ErrorCode;
import iwish.common.protocol.Request;
import iwish.common.protocol.Response;
import iwish.server.features.chat.domain.ChatError;
import iwish.server.features.chat.domain.ChatException;
import iwish.server.features.chat.domain.ChatRoomRecord;

final class ChatResponses {
    private ChatResponses() {
    }

    static Response malformed(Request request) {
        return Response.error(request.getType(), request.getRequestId(),
                ErrorCode.VALIDATION_FAILED, "Malformed request");
    }

    static Response error(Request request, ChatException e) {
        return Response.error(request.getType(), request.getRequestId(),
                toErrorCode(e.getError()), e.getMessage());
    }

    static ErrorCode toErrorCode(ChatError error) {
        switch (error) {
            case NOT_FOUND:
                return ErrorCode.NOT_FOUND;
            case NOT_FRIENDS:
                return ErrorCode.NOT_FRIENDS;
            case ROOM_READ_ONLY:
                return ErrorCode.ROOM_READ_ONLY;
            case CANNOT_CHAT_WITH_SELF:
            case INVALID_MESSAGE:
            case CANNOT_LEAVE:
                return ErrorCode.VALIDATION_FAILED;
            default:
                return ErrorCode.SERVER_ERROR;
        }
    }

    static ChatRoom toDto(ChatRoomRecord room, int userId) {
        if (room.getType() == ChatRoomType.DIRECT) {
            int other = (userId == room.getUserLowId()) ? room.getUserHighId() : room.getUserLowId();
            return new ChatRoom(room.getRoomId(), room.getType(), other, null, room.getMemberNames(), false);
        }
        return new ChatRoom(room.getRoomId(), room.getType(), null, room.getWishItemId(),
                room.getMemberNames(), room.isReadOnly());
    }
}
