package iwish.client.features.friends.application;

import java.util.List;

final class FriendsSampleData {

    private FriendsSampleData() {
    }

    static List<Friend> friends() {
        return List.of(
                new Friend(2, "Mariam", "mariam@iwish.local", true),
                new Friend(4, "Eslam", "eslam@iwish.local", false),
                new Friend(5, "Nada", "nada@iwish.local", true));
    }

    static List<FriendRequest> requests() {
        return List.of(
                new FriendRequest(1, 6, "Sara", "sara@iwish.local"),
                new FriendRequest(2, 7, "Omar", "omar@iwish.local"));
    }
}
