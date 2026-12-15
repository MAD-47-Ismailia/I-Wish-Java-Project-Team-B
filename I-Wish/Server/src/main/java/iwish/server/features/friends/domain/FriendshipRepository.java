package iwish.server.features.friends.domain;

import java.util.List;
import java.util.Optional;

public interface FriendshipRepository {
    Optional<Friendship> findByPair(UserPair pair);

    List<Friendship> findAllAcceptedByUserId(int userId);

    List<Friendship> findPendingByRecipientId(int userId);

    Friendship insert(Friendship friendship);

    void update(Friendship friendship);
}
