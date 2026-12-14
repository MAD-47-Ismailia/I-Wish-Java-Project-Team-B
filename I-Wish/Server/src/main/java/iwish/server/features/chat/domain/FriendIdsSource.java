package iwish.server.features.chat.domain;

import java.util.Collections;
import java.util.List;

/** Where the chat feature learns who a user's friends are, so presence can reach all of them. */
public interface FriendIdsSource {
    /** A source that knows no friends. Presence then only reaches chat partners. */
    FriendIdsSource NONE = new FriendIdsSource() {
        @Override
        public List<Integer> friendIdsOf(int userId) {
            return Collections.emptyList();
        }
    };

    List<Integer> friendIdsOf(int userId);
}
