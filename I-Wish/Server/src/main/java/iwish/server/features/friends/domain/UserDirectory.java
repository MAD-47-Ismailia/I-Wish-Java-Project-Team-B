package iwish.server.features.friends.domain;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;

public interface UserDirectory {
    boolean isActiveUser(int userId);

    Map<Integer, UserProfile> findProfiles(Collection<Integer> userIds);

    Optional<Integer> findIdByEmail(String email);
}
