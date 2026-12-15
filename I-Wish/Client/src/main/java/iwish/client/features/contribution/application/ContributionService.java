package iwish.client.features.contribution.application;

import iwish.client.core.network.ServerTransport;
import iwish.client.core.network.ServiceException;
import iwish.client.core.network.UserMessages;
import iwish.client.features.friends.application.Friend;
import iwish.client.features.friends.application.FriendsService;
import iwish.common.contribution.ContributeRequest;
import iwish.common.protocol.ErrorCode;
import iwish.common.protocol.MessageType;
import iwish.common.protocol.Request;
import iwish.common.protocol.Response;
import iwish.common.wishlist.FriendWishItem;
import iwish.common.wishlist.ListFriendWishlistRequest;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class ContributionService {

    public static final String MSG_ITEM_GONE = "This item is no longer on the wish list.";
    public static final String MSG_NOT_FRIENDS = "You can only contribute to a friend's wish list.";
    public static final String MSG_NOT_OPEN = "This item is no longer collecting money.";
    public static final String MSG_EXCEEDS = "The amount is more than what is left.";
    public static final String MSG_SERVER_ERROR = UserMessages.GENERIC;

    private final ServerTransport connection;
    private final FriendsService friendsService;
    private final ContributionValidator validator = new ContributionValidator();

    public ContributionService(ServerTransport connection, FriendsService friendsService) {
        this.connection = Objects.requireNonNull(connection, "connection");
        this.friendsService = Objects.requireNonNull(friendsService, "friendsService");
    }

    public List<ContributionItem> listItems() {
        List<ContributionItem> items = new ArrayList<>();
        for (Friend friend : friendsService.listFriends()) {
            Response response = connection.send(Request.of(
                    MessageType.WISHLIST_LIST_FRIEND, new ListFriendWishlistRequest(friend.userId())));
            check(response);
            if (!(response.getPayload() instanceof List<?> wishItems)) {
                throw new ServiceException(ErrorCode.SERVER_ERROR, MSG_SERVER_ERROR);
            }
            for (Object item : wishItems) {
                if (item instanceof FriendWishItem wish && "OPEN".equals(wish.getStatus())) {
                    items.add(new ContributionItem(wish.getWishItemId(),
                            wish.getProductName() + " for " + friend.displayName(),
                            wish.getTargetPrice(), wish.getCollected()));
                }
            }
        }
        return items;
    }

    public List<ContributionItem> contribute(Map<Integer, BigDecimal> amounts) {
        if (amounts.isEmpty()) {
            throw new IllegalArgumentException(ContributionValidator.MSG_NOTHING_ENTERED);
        }
        List<ContributionItem> current = listItems();
        for (Map.Entry<Integer, BigDecimal> entry : amounts.entrySet()) {
            ContributionItem item = find(current, entry.getKey());
            String error = validator.validateAmount(entry.getValue().toPlainString(), item.remaining());
            if (error != null) {
                throw new IllegalArgumentException(item.name() + ": " + error);
            }
        }
        for (Map.Entry<Integer, BigDecimal> entry : amounts.entrySet()) {
            check(connection.send(Request.of(MessageType.CONTRIBUTION_CREATE,
                    new ContributeRequest(entry.getKey(), entry.getValue()))));
        }
        return listItems();
    }

    private static ContributionItem find(List<ContributionItem> items, int wishItemId) {
        for (ContributionItem item : items) {
            if (item.wishItemId() == wishItemId) {
                return item;
            }
        }
        throw new IllegalArgumentException(MSG_ITEM_GONE);
    }

    private static void check(Response response) {
        if (response.isSuccess()) {
            return;
        }
        ErrorCode code = response.getError() == null ? ErrorCode.SERVER_ERROR : response.getError();
        switch (code) {
            case NOT_FOUND:
                throw new ServiceException(code, MSG_ITEM_GONE);
            case NOT_FRIENDS:
                throw new ServiceException(code, MSG_NOT_FRIENDS);
            case ITEM_NOT_OPEN:
                throw new ServiceException(code, MSG_NOT_OPEN);
            case AMOUNT_EXCEEDS_REMAINING:
                throw new ServiceException(code, MSG_EXCEEDS);
            default:
                throw new ServiceException(code, MSG_SERVER_ERROR);
        }
    }
}
