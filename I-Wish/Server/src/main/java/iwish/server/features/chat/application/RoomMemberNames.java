package iwish.server.features.chat.application;

import iwish.common.chat.ChatRoomType;
import iwish.server.features.chat.domain.ChatRoomRecord;
import iwish.server.features.chat.domain.ChatRoomRepository;
import java.util.ArrayList;
import java.util.List;

final class RoomMemberNames {
    private RoomMemberNames() {
    }

    static ChatRoomRecord attach(ChatRoomRepository rooms, ChatRoomRecord room) {
        List<Integer> memberIds = new ArrayList<>();
        if (room.getType() == ChatRoomType.DIRECT) {
            memberIds.add(room.getUserLowId());
            memberIds.add(room.getUserHighId());
        } else {
            memberIds.addAll(rooms.findMemberIds(room.getRoomId()));
        }
        return room.withMemberNames(rooms.findUserNames(memberIds));
    }
}
