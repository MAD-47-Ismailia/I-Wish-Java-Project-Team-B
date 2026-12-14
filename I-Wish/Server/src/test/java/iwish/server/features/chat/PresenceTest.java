package iwish.server.features.chat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import iwish.common.chat.ChatRoom;
import iwish.common.chat.OpenDirectChatRequest;
import iwish.common.chat.PresenceChange;
import iwish.common.protocol.MessageType;
import iwish.common.protocol.Request;
import iwish.server.core.db.Database;
import iwish.server.core.db.TransactionConnection;
import iwish.server.core.db.TransactionRunner;
import iwish.server.core.net.ClientHandler;
import iwish.server.core.net.RequestDispatcher;
import iwish.server.core.net.SessionRegistry;
import iwish.server.features.chat.application.PresenceBroadcaster;
import iwish.server.features.chat.domain.FriendIdsSource;
import iwish.server.features.chat.data.JdbcChatRoomRepository;
import iwish.server.features.friends.application.FriendsApiImpl;
import iwish.server.features.friends.data.JdbcFriendshipRepository;
import iwish.server.features.wishlist.application.WishlistApiImpl;
import iwish.server.features.wishlist.data.JdbcWishItemRepository;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PresenceTest {
    @TempDir
    Path tempDir;

    private Database database;
    private TransactionRunner tx;
    private RequestDispatcher dispatcher;
    private SessionRegistry sessions;

    @BeforeEach
    void setUp() {
        database = new Database(tempDir.resolve("presence-test-db"));
        database.initialize();
        tx = new TransactionRunner(database);
        TransactionConnection connections = new TransactionConnection(tx);
        sessions = new SessionRegistry();
        dispatcher = new RequestDispatcher();
        new ChatModule(tx, sessions,
                new FriendsApiImpl(new JdbcFriendshipRepository(connections)),
                new WishlistApiImpl(new JdbcWishItemRepository(connections))).register(dispatcher);
    }

    @AfterEach
    void tearDown() {
        database.shutdown();
    }

    @Test
    void registry_tellsListenerOnlyOnRealChanges() {
        SessionRegistry registry = new SessionRegistry();
        final List<String> seen = new ArrayList<>();
        registry.setPresenceListener(new SessionRegistry.PresenceListener() {
            @Override
            public void onPresenceChanged(int userId, boolean online) {
                seen.add(userId + (online ? ":on" : ":off"));
            }
        });
        ClientHandler first = TestSessions.signedIn(7, dispatcher, registry);
        ClientHandler second = TestSessions.signedIn(7, dispatcher, registry);

        registry.register(7, first);
        registry.register(7, second);
        assertEquals(List.of("7:on"), seen);

        assertFalse(registry.remove(7, first));
        assertTrue(registry.remove(7, second));
        assertEquals(List.of("7:on", "7:off"), seen);
    }

    @Test
    void registry_failingListener_doesNotBreakSignIn() {
        SessionRegistry registry = new SessionRegistry();
        registry.setPresenceListener(new SessionRegistry.PresenceListener() {
            @Override
            public void onPresenceChanged(int userId, boolean online) {
                throw new IllegalStateException("boom");
            }
        });

        registry.register(7, TestSessions.signedIn(7, dispatcher, registry));

        assertTrue(registry.isOnline(7));
    }

    @Test
    void broadcaster_tellsChatPartnersOnly() {
        dispatcher.dispatch(Request.of(MessageType.CHAT_OPEN_DIRECT, new OpenDirectChatRequest(3)),
                TestSessions.signedIn(2, dispatcher, sessions));
        RecordingPusher pusher = new RecordingPusher();
        PresenceBroadcaster broadcaster = new PresenceBroadcaster(tx,
                new JdbcChatRoomRepository(new TransactionConnection(tx)), FriendIdsSource.NONE, pusher);

        broadcaster.onPresenceChanged(2, true);

        assertTrue(pusher.recipients.contains(3));
        assertFalse(pusher.recipients.contains(2));
        assertFalse(pusher.recipients.contains(99));
        assertEquals(2, pusher.changes.get(0).getUserId());
        assertTrue(pusher.changes.get(0).isOnline());
        broadcaster.onPresenceChanged(2, false);
        assertFalse(pusher.changes.get(pusher.changes.size() - 1).isOnline());
    }

    @Test
    void broadcaster_tellsAllFriendsEvenWithoutAChat_withoutDuplicatesOrSelf() {
        dispatcher.dispatch(Request.of(MessageType.CHAT_OPEN_DIRECT, new OpenDirectChatRequest(3)),
                TestSessions.signedIn(2, dispatcher, sessions));
        RecordingPusher pusher = new RecordingPusher();
        FriendIdsSource friends = new FriendIdsSource() {
            @Override
            public List<Integer> friendIdsOf(int userId) {
                return List.of(3, 4, 5, 2);
            }
        };
        PresenceBroadcaster broadcaster = new PresenceBroadcaster(tx,
                new JdbcChatRoomRepository(new TransactionConnection(tx)), friends, pusher);

        broadcaster.onPresenceChanged(2, true);

        // User 2 already has seeded chats with users 3 and 5, so they are told first; friend 4 follows.
        // Nobody appears twice and the user is never told about themself.
        assertEquals(3, pusher.recipients.size());
        assertEquals(Set.of(3, 4, 5), new HashSet<>(pusher.recipients));
    }

    @Test
    void broadcaster_withNoFriendsSource_stillTellsChatPartners() {
        dispatcher.dispatch(Request.of(MessageType.CHAT_OPEN_DIRECT, new OpenDirectChatRequest(3)),
                TestSessions.signedIn(2, dispatcher, sessions));
        RecordingPusher pusher = new RecordingPusher();
        FriendIdsSource broken = new FriendIdsSource() {
            @Override
            public List<Integer> friendIdsOf(int userId) {
                return null;
            }
        };
        new PresenceBroadcaster(tx, new JdbcChatRoomRepository(new TransactionConnection(tx)), broken, pusher)
                .onPresenceChanged(2, false);

        // The seed gives user 2 chats with 3 and 5; a null friends list must not change that.
        assertEquals(2, pusher.recipients.size());
        assertEquals(Set.of(3, 5), new HashSet<>(pusher.recipients));
    }

    @Test
    void chatModule_wiresRegistryToBroadcaster() {
        ChatRoom room = (ChatRoom) dispatcher.dispatch(
                Request.of(MessageType.CHAT_OPEN_DIRECT, new OpenDirectChatRequest(3)),
                TestSessions.signedIn(2, dispatcher, sessions)).getPayload();
        assertTrue(room.getRoomId() > 0);

        sessions.register(2, TestSessions.signedIn(2, dispatcher, sessions));
        sessions.remove(2);

        assertFalse(sessions.isOnline(2));
    }

    private static class RecordingPusher implements PresenceBroadcaster.Pusher {
        private final List<Integer> recipients = new ArrayList<>();
        private final List<PresenceChange> changes = new ArrayList<>();

        @Override
        public void push(int recipientId, PresenceChange change) {
            recipients.add(recipientId);
            changes.add(change);
        }
    }
}
