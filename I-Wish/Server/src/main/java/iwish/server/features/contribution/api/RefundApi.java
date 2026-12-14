package iwish.server.features.contribution.api;

public interface RefundApi {
    int refundItem(int wishItemId);

    int refundBetweenFriends(int userId, int otherUserId);
}
