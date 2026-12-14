package iwish.server.features.chat.application;

import iwish.common.chat.ChatRoomType;
import iwish.server.features.chat.domain.ChatRoomRecord;
import iwish.server.features.chat.domain.ChatRoomRepository;
import java.util.ArrayList;
import java.util.List;

public final class RoomRecipients {
    private RoomRecipients() {
    }

    public static List<Integer> otherThan(int actorId, ChatRoomRecord room, ChatRoomRepository rooms, ChatAccessGuard guard) {
        List<Integer> recipients = new ArrayList<>();
        if (room.getType() == ChatRoomType.DIRECT) {
            int other = (actorId == room.getUserLowId()) ? room.getUserHighId() : room.getUserLowId();
            recipients.add(other);
        } else {
            for (Integer memberId : rooms.findMemberIds(room.getRoomId())) {
                if (memberId != actorId && guard.canAccess(memberId, room)) {
                    recipients.add(memberId);
                }
            }
        }
        return recipients;
    }
}
