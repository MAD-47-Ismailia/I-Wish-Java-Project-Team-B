package iwish.server.features.friends.domain;

import java.util.Collection;
import java.util.Map;

public interface UserDirectory {
    boolean isActiveUser(int userId);

    Map<Integer, UserProfile> findProfiles(Collection<Integer> userIds);
}
