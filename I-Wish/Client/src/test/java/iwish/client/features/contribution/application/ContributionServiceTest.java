package iwish.client.features.contribution.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import iwish.client.core.network.FakeTransport;
import iwish.client.core.network.ServiceException;
import iwish.client.core.network.UserMessages;
import iwish.client.features.friends.application.FriendsService;
import iwish.common.contribution.ContributeRequest;
import iwish.common.friends.FriendDto;
import iwish.common.protocol.ErrorCode;
import iwish.common.protocol.MessageType;
import iwish.common.protocol.Response;
import iwish.common.wishlist.FriendWishItem;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ContributionServiceTest {

    private static FakeTransport server() {
        return new FakeTransport()
                .on(MessageType.FRIENDS_LIST, r -> Response.ok(r.getType(), r.getRequestId(),
                        new ArrayList<>(List.of(new FriendDto(4, "Nada", "nada@iwish.com", true)))))
                .on(MessageType.WISHLIST_LIST_FRIEND, r -> Response.ok(r.getType(), r.getRequestId(),
                        new ArrayList<>(List.of(
                                wish(1, "Lamp", "300.00", "100.00", "OPEN"),
                                wish(2, "Book", "200.00", "200.00", "FUNDED")))));
    }

    private static FriendWishItem wish(int id, String name, String price, String collected, String status) {
        return new FriendWishItem(id, 4, id, name, new BigDecimal(price), new BigDecimal(collected), 3, null, status);
    }

    private static ContributionService service(FakeTransport server) {
        return new ContributionService(server, new FriendsService(server));
    }

    @Test
    void listItems_showsOnlyOpenItemsOfFriends() {
        List<ContributionItem> items = service(server()).listItems();
        assertEquals(1, items.size());
        assertEquals("Lamp for Nada", items.get(0).name());
        assertEquals(new BigDecimal("200.00"), items.get(0).remaining());
    }

    @Test
    void contribute_validAmount_sendsOneRequestPerItem() {
        FakeTransport server = server();
        service(server).contribute(Map.of(1, new BigDecimal("50")));
        assertEquals(new ContributeRequest(1, new BigDecimal("50")),
                server.sent(MessageType.CONTRIBUTION_CREATE).get(0).getPayload());
    }

    @Test
    void contribute_amountAboveRemaining_sendsNothing() {
        FakeTransport server = server();
        assertThrows(IllegalArgumentException.class,
                () -> service(server).contribute(Map.of(1, new BigDecimal("250"))));
        assertTrue(server.sent(MessageType.CONTRIBUTION_CREATE).isEmpty());
    }

    @Test
    void contribute_serverSaysExceeds_throwsReadableMessage() {
        FakeTransport server = server().on(MessageType.CONTRIBUTION_CREATE,
                r -> Response.error(r.getType(), r.getRequestId(), ErrorCode.AMOUNT_EXCEEDS_REMAINING, "x"));
        ContributionService.Outcome outcome = service(server).contribute(Map.of(1, new BigDecimal("150")));
        assertEquals(BigDecimal.ZERO, outcome.paid());
        assertEquals(List.of("Lamp for Nada: " + ContributionService.MSG_EXCEEDS), outcome.problems());
    }

    @Test
    void contribute_noAnswerFromServer_reportsUnconfirmedAndStillRefreshes() {
        FakeTransport server = server().on(MessageType.CONTRIBUTION_CREATE, r -> {
            throw new ServiceException(UserMessages.GENERIC);
        });
        ContributionService.Outcome outcome = service(server).contribute(Map.of(1, new BigDecimal("50")));
        assertEquals(List.of("Lamp for Nada: " + ContributionService.MSG_UNCONFIRMED), outcome.problems());
        assertEquals(1, outcome.items().size());
    }
}
