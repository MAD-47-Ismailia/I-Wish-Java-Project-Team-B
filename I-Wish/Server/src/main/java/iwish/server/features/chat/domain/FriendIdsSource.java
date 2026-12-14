package iwish.server.features.chat.domain;

import java.util.Collections;
import java.util.List;

public interface FriendIdsSource {
    FriendIdsSource NONE = new FriendIdsSource() {
        @Override
        public List<Integer> friendIdsOf(int userId) {
            return Collections.emptyList();
        }
    };

    List<Integer> friendIdsOf(int userId);
}
