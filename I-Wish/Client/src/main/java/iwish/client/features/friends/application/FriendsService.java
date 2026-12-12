package iwish.client.features.friends.application;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class FriendsService {

    public static final String MSG_ALREADY_FRIENDS = "You are already friends with this user.";
    public static final String MSG_ALREADY_SENT = "A friend request to this email is already pending.";
    public static final String MSG_REQUEST_NOT_FOUND = "This friend request is no longer available.";

    private final List<Friend> friends = new ArrayList<>();
    private final List<FriendRequest> requests = new ArrayList<>();
    private final List<String> sentRequests = new ArrayList<>();

    public FriendsService() {
        this(FriendsSampleData.friends(), FriendsSampleData.requests());
    }

    public FriendsService(List<Friend> friends, List<FriendRequest> requests) {
        this.friends.addAll(friends);
        this.requests.addAll(requests);
    }

    public synchronized List<Friend> listFriends() {
        return List.copyOf(friends);
    }

    public synchronized List<FriendRequest> listFriendRequests() {
        return List.copyOf(requests);
    }

    public synchronized void sendFriendRequest(String email) {
        String normalized = normalizeEmail(email);
        for (Friend friend : friends) {
            if (friend.email().equalsIgnoreCase(normalized)) {
                throw new IllegalStateException(MSG_ALREADY_FRIENDS);
            }
        }
        if (sentRequests.contains(normalized)) {
            throw new IllegalStateException(MSG_ALREADY_SENT);
        }
        for (FriendRequest request : requests) {
            if (request.email().equalsIgnoreCase(normalized)) {
                acceptFriendRequest(request.requestId());
                return;
            }
        }
        sentRequests.add(normalized);
    }

    public synchronized void acceptFriendRequest(int requestId) {
        FriendRequest request = takeRequest(requestId);
        friends.add(new Friend(request.fromUserId(), request.displayName(), request.email(), false));
    }

    public synchronized void declineFriendRequest(int requestId) {
        takeRequest(requestId);
    }

    public synchronized void removeFriend(int userId) {
        friends.removeIf(friend -> friend.userId() == userId);
    }

    public synchronized int pendingRequestCount() {
        return requests.size();
    }

    public synchronized boolean isRequestSentTo(String email) {
        return sentRequests.contains(normalizeEmail(email));
    }

    private FriendRequest takeRequest(int requestId) {
        for (int i = 0; i < requests.size(); i++) {
            if (requests.get(i).requestId() == requestId) {
                return requests.remove(i);
            }
        }
        throw new IllegalStateException(MSG_REQUEST_NOT_FOUND);
    }

    private static String normalizeEmail(String email) {
        return email == null ? "" : email.strip().toLowerCase(Locale.ROOT);
    }
}
